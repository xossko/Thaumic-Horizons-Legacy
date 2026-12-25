package horizonslegacy.vat;

import horizonslegacy.soul.SoulContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.NetworkHooks;

/** A player's click on any block of a vat (Thaumic Horizons' TileVat.activate). */
final class VatClicks {
    private VatClicks() {
    }

    /** `hatch`: the middle of the lid or the liquid was clicked, the way in and out. */
    static InteractionResult click(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit, boolean hatch) {
        VatBlockEntity vat = VatShape.vatOf(level, pos, state);
        if (vat == null) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (hatch && pos.equals(vat.getBlockPos()) && hit.getDirection() == Direction.UP && standsOnLid(held)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (vat.isInside(player)) {
            vat.release(player);
        } else if (!useJar(vat, level, player, held)) {
            if (hatch && vat.mode() == VatMode.IDLE && vat.subject() == null && !vat.holdsUnknown() && !player.isSpectator()) {
                vat.admit(player);
            } else if (player instanceof ServerPlayer server) {
                NetworkHooks.openScreen(server, vat, vat.getBlockPos());
            }
        }
        return InteractionResult.CONSUME;
    }

    /** The matrix and the beacon are set down on the lid. */
    private static boolean standsOnLid(ItemStack held) {
        return held.is(VatContent.MODIFIED_RUNIC_MATRIX.get().asItem()) || held.is(SoulContent.SOUL_BEACON.get().asItem());
    }

    private static boolean useJar(VatBlockEntity vat, Level level, Player player, ItemStack held) {
        if (CreatureJar.holdsCreature(held)) {
            if (vat.mode() != VatMode.IDLE || vat.subject() != null || vat.holdsUnknown()) {
                return false;
            }
            LivingEntity creature = CreatureJar.creature(held, level);
            if (creature == null) {
                return false;
            }
            held.shrink(1);
            vat.setCreature(creature);
            give(player, CreatureJar.empty());
            return true;
        }
        if (CreatureJar.holdsSoul(held)) {
            if (vat.mode() != VatMode.BODY || vat.bodyTraits().size() > 1) {
                return false;
            }
            Villager villager = CreatureJar.villager(held, level, vat.getBlockPos());
            if (villager == null) {
                return false;
            }
            held.shrink(1);
            vat.takeBody();
            vat.setCreature(villager);
            VatSounds.play(level, vat.getBlockPos(), thaumiclegacy.api.LegacyIds.Sounds.WHISPERS, net.minecraft.sounds.SoundSource.BLOCKS, 1f, level.random.nextFloat());
            vat.sparkle(0xFFFFFF, 20);
            give(player, CreatureJar.empty());
            return true;
        }
        if (CreatureJar.isEmpty(held) && vat.mode() == VatMode.IDLE && vat.creature() != null) {
            ItemStack jar = CreatureJar.of(vat.creature());
            held.shrink(1);
            vat.setCreature(null);
            give(player, jar);
            return true;
        }
        return false;
    }

    private static void give(Player player, ItemStack stack) {
        // not Inventory.add: in creative play that lets what does not fit vanish
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }
}
