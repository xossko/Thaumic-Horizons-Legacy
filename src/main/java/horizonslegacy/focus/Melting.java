package horizonslegacy.focus;

import horizonslegacy.HorizonsLegacy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What great heat makes of a block at once, without a furnace: the focus of liquefaction, the clouds of a pocket plane and whatever else
 * burns the land go by it. The tags say which blocks; plants and explosives of any mod are known by their class as well.
 */
public enum Melting {
    /** Heat does nothing special to it: it may still smelt or burn. */
    NOTHING,
    /** Gone: snow, leaves, plants, vines, cobwebs. */
    AWAY,
    /** Ice turns to water, or to nothing where water does not last. */
    WATER,
    /** Grass burns off its soil. */
    DIRT,
    /** An explosive goes off. */
    BLAST,
    /** Stone turns to lava. */
    LAVA;

    public static final TagKey<Block> MELTS_AWAY = tag("melts_away");
    public static final TagKey<Block> MELTS_TO_WATER = tag("melts_to_water");
    public static final TagKey<Block> MELTS_TO_DIRT = tag("melts_to_dirt");
    public static final TagKey<Block> MELTS_TO_LAVA = tag("melts_to_lava");

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, HorizonsLegacy.id(name));
    }

    public static Melting of(BlockState state) {
        if (state.is(MELTS_TO_LAVA)) {
            return LAVA;
        }
        if (state.getBlock() instanceof TntBlock) {
            return BLAST;
        }
        if (state.is(MELTS_TO_DIRT)) {
            return DIRT;
        }
        if (state.is(MELTS_TO_WATER)) {
            return WATER;
        }
        return state.is(MELTS_AWAY) || state.getBlock() instanceof BushBlock || state.getBlock() instanceof LeavesBlock ? AWAY : NOTHING;
    }

    /** Does it to the block there. False for {@link #NOTHING}. Server. */
    public boolean apply(Level level, BlockPos pos, @Nullable LivingEntity by) {
        switch (this) {
            case AWAY -> level.removeBlock(pos, false);
            case WATER -> {
                if (level.dimensionType().ultraWarm()) {
                    level.removeBlock(pos, false);
                } else {
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                }
            }
            case DIRT -> level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            case BLAST -> {
                level.getBlockState(pos).onCaughtFire(level, pos, null, by);
                level.removeBlock(pos, false);
            }
            case LAVA -> level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Sets the block there on fire. Server. */
    public static void burn(Level level, BlockPos pos) {
        freeBees(level, pos);
        level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
    }

    /** The bees fly out of a hive that is about to be gone, as from one with a fire beside it. Server. */
    public static void freeBees(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive) {
            hive.emptyAllLivingFromHive(null, hive.getBlockState(), BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
        }
    }

    /** What a furnace makes of one of these, a new stack; empty when it does not smelt. */
    public static ItemStack smelted(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        SimpleContainer furnace = new SimpleContainer(stack.copyWithCount(1));
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, furnace, level)
                .map(recipe -> recipe.assemble(furnace, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
