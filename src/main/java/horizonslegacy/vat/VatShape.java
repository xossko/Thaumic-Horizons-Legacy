package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.material.Fluids;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/**
 * The body of a vat: three by three blocks and four high. A wand makes it of greatwood planks and alchemical constructs (the lid and the
 * base), glass and two blocks of water; when one of its blocks goes, the others turn back into those. (The vat of Thaumic Horizons'
 * WandManagerTH and TileVatSlave.)
 */
final class VatShape {
    /** Layers from the lid (0) down to the base (3). */
    static final int BASE = 3;
    private static final int PRICE = 5000;

    private VatShape() {
    }

    /** What forming a vat takes from the wand, in centivis. */
    static AspectList price() {
        return new AspectList().add(Aspects.get("aqua"), PRICE).add(Aspects.get("terra"), PRICE).add(Aspects.get("ordo"), PRICE);
    }

    static Block planks() {
        return BuiltInRegistries.BLOCK.get(LegacyIds.Blocks.GREATWOOD_PLANKS);
    }

    static Block construct() {
        return BuiltInRegistries.BLOCK.get(LegacyIds.Blocks.ALCHEMICAL_CONSTRUCT);
    }

    /** The plain block at a spot of a layer, before a vat is formed and after it is broken. */
    static BlockState plain(int layer, VatSpot spot) {
        boolean axis = spot == VatSpot.CENTER;
        if (layer == 0 || layer == BASE) {
            return (axis ? construct() : planks()).defaultBlockState();
        }
        return (axis ? Blocks.WATER : Blocks.GLASS).defaultBlockState();
    }

    private static BlockState formed(int layer, VatSpot spot) {
        if (layer == 0 || layer == BASE) {
            return VatContent.VAT_CASING.get().defaultBlockState().setValue(VatCasingBlock.HALF, layer == 0 ? Half.TOP : Half.BOTTOM)
                    .setValue(VatCasingBlock.SPOT, spot);
        }
        if (spot == VatSpot.CENTER) {
            return VatContent.VAT_INTERIOR.get().defaultBlockState();
        }
        return VatContent.VAT_GLASS.get().defaultBlockState().setValue(VatGlassBlock.HALF, layer == 1 ? Half.TOP : Half.BOTTOM)
                .setValue(VatGlassBlock.SPOT, spot);
    }

    private static BlockPos at(BlockPos vat, int layer, VatSpot spot) {
        return vat.offset(spot.x, -layer, spot.z);
    }

    // ---- forming ----

    /** A wand used on one of the blocks a vat is made of. */
    static InteractionResult form(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !VatResearch.known(player, VatResearch.CURATIVE_VAT)) {
            return InteractionResult.PASS;
        }
        BlockPos lid = find(level, context.getClickedPos());
        if (lid == null || !mayChange(level, player, lid)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return ThaumicLegacyApi.wands().spend(context.getItemInHand(), player, price(), true, true) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!ThaumicLegacyApi.wands().spend(context.getItemInHand(), player, price(), true, false)) {
            return InteractionResult.PASS;
        }
        for (int layer = BASE; layer >= 0; layer--) {
            for (VatSpot spot : VatSpot.values()) {
                level.setBlock(at(lid, layer, spot), formed(layer, spot), Block.UPDATE_ALL);
            }
        }
        VatSounds.play(level, lid, LegacyIds.Sounds.WAND, SoundSource.BLOCKS, 1f, 1f);
        return InteractionResult.CONSUME;
    }

    private static boolean mayChange(Level level, Player player, BlockPos lid) {
        return player.mayBuild() && level.mayInteract(player, lid) && level.mayInteract(player, lid.below(BASE));
    }

    /** The middle of the lid of the unformed vat this block belongs to, or null. */
    @Nullable
    private static BlockPos find(Level level, BlockPos clicked) {
        for (int up = 0; up <= BASE; up++) {
            for (VatSpot spot : VatSpot.values()) {
                BlockPos lid = clicked.offset(-spot.x, up, -spot.z);
                if (complete(level, lid)) {
                    return lid;
                }
            }
        }
        return null;
    }

    private static boolean complete(LevelReader level, BlockPos lid) {
        for (int layer = 0; layer <= BASE; layer++) {
            for (VatSpot spot : VatSpot.values()) {
                BlockState there = level.getBlockState(at(lid, layer, spot));
                BlockState wanted = plain(layer, spot);
                if (!there.is(wanted.getBlock()) || there.is(Blocks.WATER) && !there.getFluidState().isSourceOfType(Fluids.WATER)) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---- the formed vat ----

    /** What a formed block was made of; null for a block of no vat. */
    @Nullable
    static BlockState plain(BlockState state) {
        if (state.is(VatContent.VAT_CASING.get())) {
            return plain(state.getValue(VatCasingBlock.HALF) == Half.TOP ? 0 : BASE, state.getValue(VatCasingBlock.SPOT));
        }
        if (state.is(VatContent.VAT_GLASS.get())) {
            return plain(1, state.getValue(VatGlassBlock.SPOT));
        }
        return null;
    }

    /** The middle of the lid of the vat this formed block belongs to, or null when its vat is gone. */
    @Nullable
    static BlockPos lidOf(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.is(VatContent.VAT_CASING.get())) {
            VatSpot spot = state.getValue(VatCasingBlock.SPOT);
            return pos.offset(-spot.x, state.getValue(VatCasingBlock.HALF) == Half.TOP ? 0 : BASE, -spot.z);
        }
        if (state.is(VatContent.VAT_GLASS.get())) {
            VatSpot spot = state.getValue(VatGlassBlock.SPOT);
            return pos.offset(-spot.x, state.getValue(VatGlassBlock.HALF) == Half.TOP ? 1 : 2, -spot.z);
        }
        if (state.is(VatContent.VAT_INTERIOR.get())) {
            return level.getBlockState(pos.above()).is(VatContent.VAT_INTERIOR.get()) ? pos.above(2) : pos.above();
        }
        return null;
    }

    @Nullable
    static VatBlockEntity vatOf(@Nullable BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos lid = level == null ? null : lidOf(level, pos, state);
        return lid != null && level.getBlockEntity(lid) instanceof VatBlockEntity vat ? vat : null;
    }

    /** One of the vat's blocks is gone: the vat ends, and every other block of it turns back into what it was made of. */
    static void partGone(Level level, BlockPos pos, BlockState state) {
        VatBlockEntity vat = vatOf(level, pos, state);
        if (vat == null || level.isClientSide || !vat.startBreaking()) {
            return;
        }
        BlockPos lid = vat.getBlockPos();
        vat.spill();
        // the walls first, so that the water stays inside; the vat's own block last, as the others find it there
        for (boolean axis : new boolean[] {false, true}) {
            for (int layer = BASE; layer >= 0; layer--) {
                for (VatSpot spot : VatSpot.values()) {
                    BlockPos part = at(lid, layer, spot);
                    if ((spot == VatSpot.CENTER) == axis && !part.equals(pos) && level.getBlockState(part).is(formed(layer, spot).getBlock())) {
                        level.setBlock(part, plain(layer, spot), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }
}
