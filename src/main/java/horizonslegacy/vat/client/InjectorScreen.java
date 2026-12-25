package horizonslegacy.vat.client;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.InjectorMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The opened drum of an injector (Thaumic Horizons' GuiInjector). */
final class InjectorScreen extends PictureScreen<InjectorMenu> {
    InjectorScreen(InjectorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, HorizonsLegacy.id("textures/gui/guiinjector.png"), 175, 191);
    }
}
