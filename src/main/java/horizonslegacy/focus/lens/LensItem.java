package horizonslegacy.focus.lens;

import horizonslegacy.core.Reequip;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An arcane lens as an item: carried loose or in a lens case until it is put into headgear. */
public class LensItem extends Item {
    private final Lens lens;

    public LensItem(Lens lens, Properties properties) {
        super(properties.stacksTo(1));
        this.lens = lens;
    }

    public Lens lens() {
        return lens;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return Reequip.legacy(before, after, slotChanged);
    }
}
