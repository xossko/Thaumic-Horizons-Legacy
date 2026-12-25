package horizonslegacy.construct;

import horizonslegacy.core.Reequip;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An item that the hand does not lower at each change of its data, only for another item or slot. */
abstract class SteadyItem extends Item {
    SteadyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return Reequip.legacy(old, now, slotChanged);
    }
}
