package horizonslegacy.soul.client;

import horizonslegacy.soul.SoulSieveMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The soul sieve's window: the sand behind the round hole sinks as it is sifted (Thaumic Horizons' GuiSoulExtractor). */
public class SoulSieveScreen extends SoulScreen<SoulSieveMenu> {
    private static final int SAND = 39;

    SoulSieveScreen(SoulSieveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "guisieve", 166);
    }

    @Override
    protected void renderWork(GuiGraphics graphics) {
        int sand = Mth.floor(SAND * menu.left());
        graphics.blit(picture, leftPos + 91, topPos + 58 - sand, 176, 166 - sand, 35, sand);
    }
}
