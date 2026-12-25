package horizonslegacy.vat;

import horizonslegacy.core.HorizonsConfig;
import horizonslegacy.recipe.SelfTrait;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.research.WarpKind;

/** What the infusions of a player's body do. (From Thaumic Horizons' EventHandlerEntity.) */
public final class SelfTraitEvents {
    private static final int PAUSE = 30;
    private static final int MEAL_PAUSE = 200;
    /** The purity of a silverwood heart shortens these by a tick for every tick they last. */
    private static final int PURGE = 20;
    private static final Set<ResourceLocation> POISONS = Set.of(new ResourceLocation("poison"), new ResourceLocation("wither"), LegacyIds.Effects.FLUX_FLU,
            LegacyIds.Effects.FLUX_PHAGE, LegacyIds.Effects.TAINT_POISON, LegacyIds.Effects.THAUMARHIA);

    private SelfTraitEvents() {
    }

    /** Gives and takes the endless effects of a body's infusions. */
    static void applyEffects(ServerPlayer player, SelfInfusions infusions) {
        if (infusions.has(SelfTrait.QUICKSILVER_LIMBS)) {
            CreatureTraitEvents.keep(player, MobEffects.JUMP);
            CreatureTraitEvents.keep(player, MobEffects.MOVEMENT_SPEED);
        }
        if (infusions.has(SelfTrait.AWAKENED_BLOOD)) {
            CreatureTraitEvents.keep(player, MobEffects.REGENERATION);
        }
        if (infusions.has(SelfTrait.DIAMONDFLESH)) {
            CreatureTraitEvents.keep(player, MobEffects.DAMAGE_RESISTANCE);
        }
        if (infusions.has(SelfTrait.CHAMELEON_SKIN)) {
            if (infusions.skinOff()) {
                CreatureTraitEvents.letGo(player, MobEffects.INVISIBILITY);
            } else {
                CreatureTraitEvents.keep(player, MobEffects.INVISIBILITY);
            }
        }
    }

    static void removeEffects(ServerPlayer player, SelfInfusions infusions) {
        if (infusions.has(SelfTrait.QUICKSILVER_LIMBS)) {
            CreatureTraitEvents.letGo(player, MobEffects.JUMP);
            CreatureTraitEvents.letGo(player, MobEffects.MOVEMENT_SPEED);
        }
        if (infusions.has(SelfTrait.AWAKENED_BLOOD)) {
            CreatureTraitEvents.letGo(player, MobEffects.REGENERATION);
        }
        if (infusions.has(SelfTrait.DIAMONDFLESH)) {
            CreatureTraitEvents.letGo(player, MobEffects.DAMAGE_RESISTANCE);
        }
        if (infusions.has(SelfTrait.CHAMELEON_SKIN)) {
            CreatureTraitEvents.letGo(player, MobEffects.INVISIBILITY);
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        SelfInfusions infusions = SelfInfusions.of(player);
        if (infusions == null || infusions.traits().isEmpty()) {
            return;
        }
        if (infusions.has(SelfTrait.AMPHIBIOUS_BREATH) && player.isInWater()) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        if (infusions.has(SelfTrait.SPIDER_CLIMB) && !infusions.climbOff()) {
            climb(player);
        }
        if (!(player instanceof ServerPlayer server)) {
            return;
        }
        if (infusions.has(SelfTrait.SILVERWOOD_HEART)) {
            purge(server);
        }
        if (infusions.has(SelfTrait.SYNTHSKIN) && player.tickCount % MEAL_PAUSE == 0 && player.getFoodData().needsFood() && player.level().isDay()
                && player.level().canSeeSky(player.blockPosition())) {
            player.getFoodData().eat(1, 0f);
        }
        if (player.tickCount % PAUSE == 0) {
            if (infusions.has(SelfTrait.WARPED_TUMOR)) {
                feedTumor(server, infusions);
            }
            applyEffects(server, infusions);
        }
    }

    /** Holds on to walls: up while pushing at one, slowly down beside one, and still while sneaking. */
    private static void climb(Player player) {
        if (player.getAbilities().flying || player.isFallFlying() || player.isPassenger() || player.isInWater() || player.isInLava() || player.isSleeping()) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        if (player.horizontalCollision) {
            player.setDeltaMovement(motion.x, player.isShiftKeyDown() ? 0 : 0.2, motion.z);
            player.resetFallDistance();
        } else if (motion.y < 0 && !player.onGround() && byWall(player)) {
            player.setDeltaMovement(motion.x, player.isShiftKeyDown() ? 0 : Math.max(motion.y, -0.15), motion.z);
            player.resetFallDistance();
        }
    }

    private static boolean byWall(Player player) {
        // no farther than the server looks for blocks round a player who seems to float (1/16): it throws out those who hang in the air
        double reach = player.getBbWidth() / 2 + 0.06;
        AABB round = new AABB(player.getX() - reach, player.getY(), player.getZ() - reach, player.getX() + reach, player.getY() + player.getBbHeight() * 0.9,
                player.getZ() + reach);
        return player.level().getBlockCollisions(player, round).iterator().hasNext();
    }

    /** Poisons are never strong in a silverwood heart, and pass twice as fast. */
    private static void purge(ServerPlayer player) {
        List<MobEffectInstance> found = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (isPoison(effect.getEffect()) && (effect.getAmplifier() > 0 || player.tickCount % PURGE == 0 && !effect.isInfiniteDuration())) {
                found.add(effect);
            }
        }
        for (MobEffectInstance effect : found) {
            int ticks = effect.isInfiniteDuration() ? MobEffectInstance.INFINITE_DURATION
                    : effect.getDuration() - (player.tickCount % PURGE == 0 ? PURGE : 0);
            player.removeEffect(effect.getEffect());
            if (ticks > 0 || effect.isInfiniteDuration()) {
                MobEffectInstance weaker = new MobEffectInstance(effect.getEffect(), ticks, 0, effect.isAmbient(), effect.isVisible(), effect.showIcon());
                weaker.setCurativeItems(effect.getCurativeItems());
                player.addEffect(weaker);
            }
        }
    }

    private static boolean isPoison(MobEffect effect) {
        return POISONS.contains(ForgeRegistries.MOB_EFFECTS.getKey(effect));
    }

    /** The tumor takes in the player's warp, the worst first, as long as it has room. */
    static void feedTumor(ServerPlayer player, SelfInfusions infusions) {
        for (WarpKind kind : new WarpKind[] {WarpKind.PERMANENT, WarpKind.STICKY, WarpKind.TEMPORARY}) {
            int room = HorizonsConfig.warpedTumorWarp() - infusions.tumorWarp();
            if (room > 0) {
                infusions.addTumorWarp(kind, ThaumicLegacyApi.knowledge().takeWarp(player, kind, room));
            }
        }
    }

    /** Taint does not touch a silverwood heart. */
    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().is(LegacyIds.DamageTypes.TAINT) && SelfInfusions.has(player, SelfTrait.SILVERWOOD_HEART)) {
            event.setCanceled(true);
        }
    }
}
