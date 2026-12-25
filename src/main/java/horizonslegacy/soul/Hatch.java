package horizonslegacy.soul;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/** What hoppers and pipes may do with a machine's slots: put things into the first ones and take them from the others. */
record Hatch(IItemHandler slots, int inputs) implements IItemHandler {
    @Override
    public int getSlots() {
        return slots.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slots.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return slot < inputs ? slots.insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return slot < inputs ? ItemStack.EMPTY : slots.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return slots.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot < inputs && slots.isItemValid(slot, stack);
    }
}
