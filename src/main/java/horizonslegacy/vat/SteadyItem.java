package horizonslegacy.vat;

import horizonslegacy.core.Reequip;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An item with stored data that lies still in the hand while the data changes. */
class SteadyItem extends Item {
    SteadyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return Reequip.legacy(before, after, slotChanged);
    }
}
