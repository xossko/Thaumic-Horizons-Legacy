package horizonslegacy.construct;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

/** The vis dynamo's switches, one for each primal (Thaumic Horizons' ContainerVisDynamo). Button n is the switch of its n-th primal. */
public class VisDynamoMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    private final DataSlot switches;

    /** The client's. */
    public VisDynamoMenu(int window) {
        this(window, ContainerLevelAccess.NULL, DataSlot.standalone());
    }

    VisDynamoMenu(int window, ContainerLevelAccess access, DataSlot switches) {
        super(ConstructContent.VIS_DYNAMO_MENU.get(), window);
        this.access = access;
        this.switches = addDataSlot(switches);
    }

    /** Whether the dynamo takes the n-th primal from a wand. */
    public boolean on(int primal) {
        return VisDynamoBlockEntity.on(switches.get(), primal);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button < 0 || button >= VisDynamoBlockEntity.PRIMALS.size()) {
            return false;
        }
        switches.set(switches.get() ^ 1 << button);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ConstructContent.VIS_DYNAMO.get());
    }
}
