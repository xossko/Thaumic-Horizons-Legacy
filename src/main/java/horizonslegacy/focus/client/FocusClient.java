package horizonslegacy.focus.client;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.focus.ContainmentFocus;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.focus.IlluminationFocus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The area's renderers, screens and keys. */
public final class FocusClient {
    private FocusClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(FocusClient::setup);
        modBus.addListener(FocusClient::overlays);
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(LensWheel.KEY));
        IEventBus game = MinecraftForge.EVENT_BUS;
        game.addListener(FocusClient::tick);
        game.addListener(LensView::tick);
        game.addListener(LensView::overlay);
        game.addListener(LensView::fog);
        game.addListener(LensView::tooltip);
        game.addListener(LensWheel::button);
        game.addListener(KirlianView::world);
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // the focus of illumination has a picture for each dye
            ItemProperties.register(FocusContent.FOCUS_ILLUMINATION.get(), HorizonsLegacy.id("dye"),
                    (stack, level, holder, seed) -> IlluminationFocus.dye(stack).getId() / 16f);
            MenuScreens.register(FocusContent.LENS_CASE_MENU.get(), LensCaseScreen::new);
        });
    }

    private static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerBelow(VanillaGuiOverlay.CROSSHAIR.id(), "kirlian_lens", KirlianView::draw);
        event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "scholars_lens", ScholarsView::draw);
        event.registerAboveAll("lens_wheel", LensWheel::draw);
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.END && game.level != null && !game.isPaused()) {
            ((ContainmentFocus) FocusContent.FOCUS_CONTAINMENT.get()).slacken(game.level);
        }
    }
}
