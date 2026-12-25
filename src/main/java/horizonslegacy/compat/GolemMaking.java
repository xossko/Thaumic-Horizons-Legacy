package horizonslegacy.compat;

import horizonslegacy.construct.AnimatedGolem;
import horizonslegacy.construct.GolemKind;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** The blocks that golem animation powder turns into golems of one kind. */
public record GolemMaking(GolemKind kind, List<ItemStack> blocks) {
    /** Every kind that has a block. Read when the tags are there. */
    public static List<GolemMaking> all() {
        Map<GolemKind, List<ItemStack>> kinds = new EnumMap<>(GolemKind.class);
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block.asItem() instanceof BlockItem item && item.getBlock() == block && item != Items.AIR && animatable(block.defaultBlockState())) {
                kinds.computeIfAbsent(GolemKind.of(block.defaultBlockState()), kind -> new ArrayList<>()).add(new ItemStack(item));
            }
        }
        return kinds.entrySet().stream().map(entry -> new GolemMaking(entry.getKey(), List.copyOf(entry.getValue()))).toList();
    }

    /** {@link AnimatedGolem#animatable} for a block that stands nowhere. */
    private static boolean animatable(BlockState state) {
        return !state.isAir() && !state.hasBlockEntity() && state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 0
                && (state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || state.is(AnimatedGolem.ANIMATABLE)) && !state.is(AnimatedGolem.NOT_ANIMATABLE);
    }
}
