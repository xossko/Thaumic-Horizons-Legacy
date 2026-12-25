package horizonslegacy.vat;

import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The opened drum of the injector in the hand; the injector itself stays where it is meanwhile (Thaumic Horizons' ContainerInjector). */
public class InjectorMenu extends StackMenu {
    private static final int[][] PLACES = {{73, 10}, {99, 20}, {107, 47}, {92, 70}, {64, 72}, {45, 51}, {49, 24}};
    /** Where in the inventory the injector is. */
    private final int held;
    private final ItemStack injector;
    private final SimpleContainer drum = new SimpleContainer(InjectorItem.CHAMBERS);

    InjectorMenu(int window, Inventory inventory, FriendlyByteBuf opened) {
        this(window, inventory, opened.readVarInt());
    }

    InjectorMenu(int window, Inventory inventory, int held) {
        super(VatContent.INJECTOR_MENU.get(), window);
        this.held = held;
        this.injector = inventory.getItem(held);
        NonNullList<ItemStack> chambers = InjectorItem.chambers(injector);
        for (int i = 0; i < PLACES.length; i++) {
            drum.setItem(i, chambers.get(i));
            addSlot(new Chamber(drum, i, PLACES[i][0], PLACES[i][1]));
        }
        if (!inventory.player.level().isClientSide) {
            drum.addListener(this::store);
        }
        addInventory(inventory, 8, 108, 166);
    }

    /** What is in the chambers is in the injector at once, whatever becomes of the open screen. */
    private void store(Container changed) {
        NonNullList<ItemStack> chambers = NonNullList.withSize(InjectorItem.CHAMBERS, ItemStack.EMPTY);
        for (int i = 0; i < chambers.size(); i++) {
            chambers.set(i, changed.getItem(i));
        }
        InjectorItem.setChambers(injector, chambers);
    }

    @Override
    protected Slot playerSlot(Inventory inventory, int index, int x, int y) {
        return index != held ? super.playerSlot(inventory, index, x, y) : new Slot(inventory, index, x, y) {
            @Override
            public boolean mayPickup(Player player) {
                return false;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        };
    }

    @Override
    public void clicked(int slot, int button, ClickType click, Player player) {
        // a number key would take the injector out past its locked slot
        if (click != ClickType.SWAP || button != held) {
            super.clicked(slot, button, click, player);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return injector.getItem() instanceof InjectorItem && player.getInventory().getItem(held) == injector;
    }

    private static final class Chamber extends Slot {
        private Chamber(Container drum, int index, int x, int y) {
            super(drum, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof InjectionItem;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
