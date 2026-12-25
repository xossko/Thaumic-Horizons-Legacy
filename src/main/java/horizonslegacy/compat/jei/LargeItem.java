package horizonslegacy.compat.jei;

import java.util.List;
import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** An item drawn twice as large as in a slot. */
enum LargeItem implements IIngredientRenderer<ItemStack> {
    INSTANCE;

    static final int SIZE = 32;

    @Override
    public void render(GuiGraphics graphics, ItemStack stack) {
        graphics.pose().pushPose();
        graphics.pose().scale(2, 2, 1);
        graphics.renderFakeItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    @SuppressWarnings("removal")
    @Override
    public List<Component> getTooltip(ItemStack stack, TooltipFlag flag) {
        return stack.getTooltipLines(Minecraft.getInstance().player, flag);
    }

    @Override
    public int getWidth() {
        return SIZE;
    }

    @Override
    public int getHeight() {
        return SIZE;
    }
}
