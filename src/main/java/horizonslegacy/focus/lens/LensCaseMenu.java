package horizonslegacy.focus.lens;

import horizonslegacy.focus.FocusContent;
import java.util.stream.IntStream;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * An open lens case (Thaumic Horizons' ContainerCase): every change goes into the case at once, the case itself cannot be moved while it is
 * open, and the window closes once it is in the hand no more.
 */
public class LensCaseMenu extends AbstractContainerMenu {
    private static final int COLUMNS = 6;
    private final Inventory inventory;
    private final int held;
    private final ItemStack box;
    private final SimpleContainer lenses = new SimpleContainer(LensCaseItem.SLOTS);

    /** @param held the inventory slot the case is in */
    public LensCaseMenu(int window, Inventory inventory, int held) {
        super(FocusContent.LENS_CASE_MENU.get(), window);
        this.inventory = inventory;
        this.held = held;
        this.box = held >= 0 && held < inventory.getContainerSize() ? inventory.getItem(held) : ItemStack.EMPTY;
        NonNullList<ItemStack> inside = LensCaseItem.contents(box);
        for (int slot = 0; slot < LensCaseItem.SLOTS; slot++) {
            lenses.setItem(slot, inside.get(slot));
        }
        if (!inventory.player.level().isClientSide) {
            lenses.addListener(this::store);
        }
        for (int slot = 0; slot < LensCaseItem.SLOTS; slot++) {
            addSlot(new LensSlot(lenses, slot, 37 + slot % COLUMNS * 18, 51 + slot / COLUMNS * 18));
        }
        for (int slot = 0; slot < 27; slot++) {
            addSlot(new Slot(inventory, slot + 9, 8 + slot % 9 * 18, 151 + slot / 9 * 18));
        }
        for (int slot = 0; slot < 9; slot++) {
            addSlot(new CarriedSlot(inventory, slot, 8 + slot * 18, 209));
        }
    }

    private void store(Container changed) {
        if (stillValid(inventory.player)) {
            LensCaseItem.store(box, IntStream.range(0, LensCaseItem.SLOTS).mapToObj(changed::getItem).toList());
        }
    }

    /** The hotbar slot of the case, or another number when it is in the other hand. */
    public int heldSlot() {
        return held;
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack there = player.getInventory().getItem(held);
        return there.is(FocusContent.LENS_CASE.get()) && (player.level().isClientSide || there == box);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // a number key would carry the open case off from under its own window
        if (type != ClickType.SWAP || button != held) {
            super.clicked(slot, button, type, player);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack before = moving.copy();
        boolean moved = index < LensCaseItem.SLOTS ? moveItemStackTo(moving, LensCaseItem.SLOTS, slots.size(), true)
                : Lens.of(moving) != null && moveItemStackTo(moving, 0, LensCaseItem.SLOTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    private static final class LensSlot extends Slot {
        private LensSlot(Container lenses, int slot, int x, int y) {
            super(lenses, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return Lens.of(stack) != null;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private final class CarriedSlot extends Slot {
        private CarriedSlot(Inventory inventory, int slot, int x, int y) {
            super(inventory, slot, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return getContainerSlot() != held;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() != held;
        }
    }
}
