package horizonslegacy.vat;

import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.soul.SoulContent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.research.WarpKind;

/**
 * A player's death: the infusions of the body end with it and the tumor gives back its warp. If the player is bound to a soul beacon that
 * stands over a vat with a body in it, the soul moves there instead of dying: it leaves its things and a burst of flux behind and wakes in
 * the new body, with the infusions that body was given. (Thaumic Horizons' EventHandlerEntity.onPlayerDeath.)
 */
public final class Reincarnation {
    private Reincarnation() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        SelfInfusions infusions = SelfInfusions.of(player);
        if (infusions != null) {
            for (WarpKind kind : WarpKind.values()) {
                if (infusions.tumorWarp(kind) > 0) {
                    ThaumicLegacyApi.knowledge().addWarp(player, kind, infusions.tumorWarp(kind));
                }
            }
            SelfInfusions.lose(player);
        }
        VatBlockEntity vat = waitingBody(player);
        if (vat != null) {
            event.setCanceled(true);
            wake(player, event.getSource(), vat);
        }
    }

    /** The vat with a body under the beacon the player is bound to, or null. */
    private static VatBlockEntity waitingBody(ServerPlayer player) {
        GlobalPos link = SoulLink.get(player);
        ServerLevel level = link == null ? null : player.server.getLevel(link.dimension());
        if (level == null || !level.isInWorldBounds(link.pos()) || !level.getBlockState(link.pos()).is(SoulContent.SOUL_BEACON.get())) {
            return null;
        }
        return level.getBlockEntity(link.pos().below()) instanceof VatBlockEntity vat && vat.mode() == VatMode.BODY ? vat : null;
    }

    private static void wake(ServerPlayer player, DamageSource cause, VatBlockEntity vat) {
        ServerLevel left = player.serverLevel();
        left.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getEyeY(), player.getZ(), 1, 0, 0, 0, 0);
        left.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1f, 1f);
        VatAccidents.spread(left, player.position(), player.getBlockY() + 2);
        leaveThings(player, cause);
        player.stopRiding();
        player.stopSleeping();
        player.closeContainer();
        player.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
        player.clearFire();
        player.setTicksFrozen(0);
        player.setAirSupply(player.getMaxAirSupply());
        player.setHealth(player.getMaxHealth());
        player.setDeltaMovement(Vec3.ZERO);
        Collection<SelfTrait> traits = vat.takeBody();
        ServerLevel level = (ServerLevel) vat.getLevel();
        BlockPos lid = vat.getBlockPos();
        player.teleportTo(level, lid.getX() + 0.5, lid.getY() - 2, lid.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        player.invulnerableTime = 60;
        vat.setPatient(player);
        vat.sparkle(0xFFFFFF, 20);
        HorizonsNetwork.toPlayer(player, new WakingMessage());
        VatSounds.play(level, lid, LegacyIds.Sounds.WHISPERS, SoundSource.PLAYERS, 1f, level.random.nextFloat());
        SelfInfusions.add(player, traits);
        ForgeEventFactory.firePlayerRespawnEvent(player, false);
    }

    /** Everything carried falls where the old body fell, by the rules of any death. */
    private static void leaveThings(ServerPlayer player, DamageSource cause) {
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (EnchantmentHelper.hasVanishingCurse(player.getInventory().getItem(slot))) {
                player.getInventory().removeItemNoUpdate(slot);
            }
        }
        player.captureDrops(new ArrayList<>());
        player.getInventory().dropAll();
        Collection<ItemEntity> dropped = player.captureDrops(null);
        List<ItemEntity> drops = dropped == null ? new ArrayList<>() : new ArrayList<>(dropped);
        if (!ForgeHooks.onLivingDrops(player, cause, drops, 0, false)) {
            drops.forEach(player.level()::addFreshEntity);
        }
    }
}
