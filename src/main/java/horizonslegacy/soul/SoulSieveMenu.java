package horizonslegacy.soul;

import horizonslegacy.vat.StackMenu;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** The soul sieve's slot (Thaumic Horizons' ContainerSoulExtractor). */
public class SoulSieveMenu extends StackMenu {
    @Nullable
    private final SoulSieveBlockEntity sieve;
    private final DataSlot left;

    SoulSieveMenu(int window, Inventory inventory, FriendlyByteBuf opened) {
        this(window, inventory, inventory.player.level().getBlockEntity(opened.readBlockPos()) instanceof SoulSieveBlockEntity there ? there : null,
                DataSlot.standalone());
    }

    SoulSieveMenu(int window, Inventory inventory, @Nullable SoulSieveBlockEntity sieve, DataSlot left) {
        super(SoulContent.SOUL_SIEVE_MENU.get(), window);
        this.sieve = sieve;
        this.left = addDataSlot(left);
        IItemHandler sand = sieve == null ? new ItemStackHandler(1) : sieve.items();
        addSlot(new SlotItemHandler(sand, 0, 64, 30));
        addInventory(inventory, 8, 84, 142);
    }

    /** The share of the block being sifted that still has souls, from 0 to 1. */
    public float left() {
        return left.get() / (float) SoulSieveBlockEntity.SCRAPS;
    }

    @Override
    public boolean stillValid(Player player) {
        return SoulContent.reaches(player, sieve);
    }
}
