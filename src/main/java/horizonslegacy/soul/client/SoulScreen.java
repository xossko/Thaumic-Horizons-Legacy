package horizonslegacy.soul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** A soul machine's window: a picture without words, and a part of it that shows how far the work is. */
abstract class SoulScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    protected final ResourceLocation picture;

    protected SoulScreen(M menu, Inventory inventory, Component title, String picture, int height) {
        super(menu, inventory, title);
        this.picture = HorizonsLegacy.id("textures/gui/" + picture + ".png");
        imageHeight = height;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        graphics.blit(picture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        renderWork(graphics);
        RenderSystem.disableBlend();
    }

    /** Draws how far the work is. */
    protected abstract void renderWork(GuiGraphics graphics);

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
