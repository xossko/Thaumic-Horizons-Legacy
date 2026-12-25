package horizonslegacy.soul;

import horizonslegacy.vat.StackMenu;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** The inspiratron's slots: paper, and what is written on it (Thaumic Horizons' ContainerInspiratron). */
public class InspiratronMenu extends StackMenu {
    @Nullable
    private final InspiratronBlockEntity inspiratron;
    private final DataSlot lines;

    InspiratronMenu(int window, Inventory inventory, FriendlyByteBuf opened) {
        this(window, inventory, inventory.player.level().getBlockEntity(opened.readBlockPos()) instanceof InspiratronBlockEntity there ? there : null,
                DataSlot.standalone());
    }

    InspiratronMenu(int window, Inventory inventory, @Nullable InspiratronBlockEntity inspiratron, DataSlot lines) {
        super(SoulContent.INSPIRATRON_MENU.get(), window);
        this.inspiratron = inspiratron;
        this.lines = addDataSlot(lines);
        IItemHandler items = inspiratron == null ? new ItemStackHandler(2) : inspiratron.items();
        addSlot(new SlotItemHandler(items, InspiratronBlockEntity.PAPER, 15, 42));
        addSlot(new SlotItemHandler(items, InspiratronBlockEntity.KNOWLEDGE, 146, 42) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addInventory(inventory, 8, 137, 195);
    }

    /** The share of the page that is written, from 0 to 1. */
    public float written() {
        return lines.get() / (float) InspiratronBlockEntity.PAGE;
    }

    @Override
    public boolean stillValid(Player player) {
        return SoulContent.reaches(player, inspiratron);
    }
}
