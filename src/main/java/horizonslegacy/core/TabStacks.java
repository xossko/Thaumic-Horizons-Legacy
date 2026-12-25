package horizonslegacy.core;

import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;

/** An item shown in the creative tab as other stacks than its plain one; adding none keeps it out of the tab. */
public interface TabStacks {
    void addTabStacks(Consumer<ItemStack> tab);
}
