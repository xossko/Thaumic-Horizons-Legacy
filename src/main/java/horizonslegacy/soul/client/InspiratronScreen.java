package horizonslegacy.soul.client;

import horizonslegacy.soul.InspiratronMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The inspiratron's window: a written page comes out below the brain (Thaumic Horizons' GuiInspiratron). */
public class InspiratronScreen extends SoulScreen<InspiratronMenu> {
    private static final int PAGE = 28;

    InspiratronScreen(InspiratronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "guiinspiratron", 219);
    }

    @Override
    protected void renderWork(GuiGraphics graphics) {
        int written = Mth.floor(PAGE * menu.written());
        graphics.blit(picture, leftPos + 66, topPos + 102, 176, 158 - written, 44, written);
    }
}
