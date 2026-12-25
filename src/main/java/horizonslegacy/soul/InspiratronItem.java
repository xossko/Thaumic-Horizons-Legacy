package horizonslegacy.soul;

import horizonslegacy.core.Reequip;
import horizonslegacy.soul.client.SoulItemLooks;
import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** The inspiratron as an item, its brain in it. */
class InspiratronItem extends BlockItem {
    InspiratronItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return Reequip.legacy(before, now, slotChanged);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        SoulItemLooks.inspiratron(consumer);
    }
}
