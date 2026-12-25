package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** The seroconverter's slots: blood, and nine places for what becomes of it (Thaumic Horizons' ContainerBloodInfuser). */
public class SeroconverterMenu extends StackMenu {
    @Nullable
    private final SeroconverterBlockEntity seroconverter;

    SeroconverterMenu(int window, Inventory inventory, FriendlyByteBuf opened) {
        this(window, inventory, inventory.player.level().getBlockEntity(opened.readBlockPos()) instanceof SeroconverterBlockEntity there ? there : null);
    }

    SeroconverterMenu(int window, Inventory inventory, @Nullable SeroconverterBlockEntity seroconverter) {
        super(VatContent.SEROCONVERTER_MENU.get(), window);
        this.seroconverter = seroconverter;
        IItemHandler items = seroconverter == null ? new ItemStackHandler(1 + SeroconverterBlockEntity.OUTPUTS) : seroconverter.items();
        addSlot(new SlotItemHandler(items, SeroconverterBlockEntity.BLOOD, 16, 37));
        for (int column = 0; column < 3; column++) {
            for (int row = 0; row < 3; row++) {
                addSlot(new SlotItemHandler(items, column * 3 + row + 1, 108 + column * 18, 19 + row * 18));
            }
        }
        addInventory(inventory, 8, 137, 195);
    }

    @Nullable
    public SeroconverterBlockEntity seroconverter() {
        return seroconverter;
    }

    @Override
    public boolean stillValid(Player player) {
        return seroconverter != null && !seroconverter.isRemoved() && player.distanceToSqr(seroconverter.getBlockPos().getCenter()) <= 64;
    }
}
