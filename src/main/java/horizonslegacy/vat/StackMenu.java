package horizonslegacy.vat;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A menu with some slots of its own first and the player's 36 after them; a shift-click moves a stack from one part to the other. */
public abstract class StackMenu extends AbstractContainerMenu {
    private int own;

    protected StackMenu(MenuType<?> type, int window) {
        super(type, window);
    }

    /** Adds the player's slots; call it when the menu's own are in. */
    protected final void addInventory(Inventory inventory, int x, int y, int hotbarY) {
        own = slots.size();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(playerSlot(inventory, column + row * 9 + 9, x + column * 18, y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(playerSlot(inventory, column, x + column * 18, hotbarY));
        }
    }

    protected Slot playerSlot(Inventory inventory, int index, int x, int y) {
        return new Slot(inventory, index, x, y);
    }

    /** The first of the menu's slots that a shift-click may fill. */
    protected int firstInput() {
        return 0;
    }

    /** Slots of the menu itself. */
    protected final int ownSlots() {
        return own;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < own ? moveItemStackTo(stack, own, slots.size(), true) : moveItemStackTo(stack, firstInput(), own, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return before;
    }
}
