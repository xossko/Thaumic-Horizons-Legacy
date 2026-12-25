package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** The vat's two places, open to whoever knows how to grow a creature in it (Thaumic Horizons' ContainerVat). */
public class VatMenu extends StackMenu {
    @Nullable
    private final VatBlockEntity vat;
    private final boolean skilled;

    VatMenu(int window, Inventory inventory, FriendlyByteBuf opened) {
        this(window, inventory, inventory.player.level().getBlockEntity(opened.readBlockPos()) instanceof VatBlockEntity vat ? vat : null);
    }

    VatMenu(int window, Inventory inventory, @Nullable VatBlockEntity vat) {
        super(VatContent.VAT_MENU.get(), window);
        this.vat = vat;
        this.skilled = VatResearch.known(inventory.player, VatResearch.INCARNATION);
        IItemHandler items = vat == null ? new ItemStackHandler(2) : vat.items();
        addSlot(new Place(items, VatBlockEntity.SAMPLE, 63, 32));
        addSlot(new Place(items, VatBlockEntity.NUTRIENTS, 96, 32));
        addInventory(inventory, 8, 127, 185);
    }

    @Nullable
    public VatBlockEntity vat() {
        return vat;
    }

    /** Whether the player may use the two places. */
    public boolean skilled() {
        return skilled;
    }

    @Override
    public boolean stillValid(Player player) {
        return vat != null && !vat.isRemoved() && player.distanceToSqr(vat.getBlockPos().getCenter()) <= 64 + 36;
    }

    private final class Place extends SlotItemHandler {
        private Place(IItemHandler items, int index, int x, int y) {
            super(items, index, x, y);
        }

        @Override
        public boolean isActive() {
            return skilled;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return skilled && super.mayPlace(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return skilled && super.mayPickup(player);
        }
    }
}
