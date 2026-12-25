package horizonslegacy.focus.lens;

import horizonslegacy.focus.FocusContent;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The arcane lenses, one of which sits in revealing headgear and shows its wearer something of its own. In the order of the wheel. */
public enum Lens {
    /** The living and the undead seen through walls (ItemLensAir). */
    KIRLIAN(() -> FocusContent.KIRLIAN_LENS.get()),
    /** The blocks looked at fade (ItemLensEarth). */
    EVANESCENT(() -> FocusContent.EVANESCENT_LENS.get()),
    /** Night sight out of water (Thaumic Horizons' ItemLensFire). */
    ILLUMINE(() -> FocusContent.ILLUMINE_LENS.get()),
    /** Names and aspects of what is looked at, scanned by the look alone (ItemLensOrderEntropy). */
    SCHOLARS(() -> FocusContent.SCHOLARS_LENS.get()),
    /** Clear sight under water (ItemLensWater). */
    ECHO(() -> FocusContent.ECHO_LENS.get());

    private final Supplier<Item> item;

    Lens(Supplier<Item> item) {
        this.item = item;
    }

    public Item item() {
        return item.get();
    }

    /** The lens a stack is, or null. */
    @Nullable
    public static Lens of(ItemStack stack) {
        return stack.getItem() instanceof LensItem lens ? lens.lens() : null;
    }
}
