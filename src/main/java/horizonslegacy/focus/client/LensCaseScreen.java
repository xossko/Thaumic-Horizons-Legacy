package horizonslegacy.focus.client;

import com.mojang.blaze3d.systems.RenderSystem;
import horizonslegacy.focus.lens.LensCaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The window of a lens case, on the picture of the focus pouch (Thaumic Horizons' GuiCase). */
public class LensCaseScreen extends AbstractContainerScreen<LensCaseMenu> {
    private static final ResourceLocation PICTURE = new ResourceLocation(ThaumicLegacyApi.MOD_ID, "textures/gui/gui_focuspouch.png");

    public LensCaseScreen(LensCaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 233;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        graphics.blit(PICTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        RenderSystem.disableBlend();
    }

    /** No words, only the mark over the case that lies open. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.heldSlot() < 9) {
            RenderSystem.enableBlend();
            graphics.blit(PICTURE, 8 + menu.heldSlot() * 18, 209, 200, 240, 0, 16, 16, 256, 256);
            RenderSystem.disableBlend();
        }
    }
}
