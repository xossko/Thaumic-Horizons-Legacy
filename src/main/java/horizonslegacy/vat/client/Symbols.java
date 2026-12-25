package horizonslegacy.vat.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Pictures of a slot's size in a colour of one's own. */
final class Symbols {
    private Symbols() {
    }

    static void tinted(GuiGraphics graphics, ResourceLocation picture, int x, int y, int colour, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, alpha);
        graphics.blit(picture, x, y, 0, 0, 16, 16, 16, 16);
        graphics.setColor(1f, 1f, 1f, 1f);
    }
}
