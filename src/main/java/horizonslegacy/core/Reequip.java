package horizonslegacy.core;

import net.minecraft.world.item.ItemStack;

/**
 * When a held item dips out of view and comes up again. 1.20.1 does it at every change of the stack's stored data; an item that
 * keeps counting something there would never rest. Items with stored data ask here from {@code shouldCauseReequipAnimation}.
 */
public final class Reequip {
    private Reequip() {
    }

    /** Only for another slot or another item. */
    public static boolean legacy(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, now);
    }
}
