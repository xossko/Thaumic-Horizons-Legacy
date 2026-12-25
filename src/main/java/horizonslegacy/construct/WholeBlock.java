package horizonslegacy.construct;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A block taken whole, as with silk touch: what it is worth as things. One half of a door or a bed holds the item, the other nothing. */
public final class WholeBlock {
    private WholeBlock() {
    }

    public static List<ItemStack> of(ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockEntity contents) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        tool.enchant(Enchantments.SILK_TOUCH, 1);
        return Block.getDrops(state, level, pos, contents, null, tool);
    }
}
