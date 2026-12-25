package horizonslegacy.compat.jei;

import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The vat seen from its front, of the pictures its blocks have. */
final class Vat {
    static final int WIDE = 3;
    static final int TALL = 4;
    private static final String[][] FRONT = {{"vatlidleftright", "vatlidcenter", "vatlidleftright"}, {"vattopleft", "vattop", "vattopright"},
            {"vatbottomleft", "vatbottom", "vatbottomright"}, {"vatbaseleftright", "vatbasesidecenter", "vatbaseleftright"}};

    private Vat() {
    }

    /** Draws it with blocks of this many pixels. */
    static void draw(GuiGraphics graphics, int x, int y, int tile) {
        TextureAtlasSprite water = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation("block/water_still"));
        for (int column = 0; column < WIDE; column++) {
            for (int row = 1; row < TALL - 1; row++) {
                // a little narrower than the glass
                graphics.blit(x + 1 + column * (tile - 1), y + row * tile, 0, tile, tile, water, 0.25f, 0.37f, 0.94f, 1);
            }
        }
        for (int row = 0; row < TALL; row++) {
            for (int column = 0; column < WIDE; column++) {
                graphics.blit(HorizonsLegacy.id("textures/block/" + FRONT[row][column] + ".png"), x + column * tile, y + row * tile, tile, tile, 0, 0, 16, 16, 16, 16);
            }
        }
    }
}
