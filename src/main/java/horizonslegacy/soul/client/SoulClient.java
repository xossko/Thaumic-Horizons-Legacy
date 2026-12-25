package horizonslegacy.soul.client;

import horizonslegacy.soul.SoulContent;
import horizonslegacy.vat.client.SteedRenderer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The area's renderers and screens. */
public final class SoulClient {
    private SoulClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(SoulClient::screens);
        modBus.addListener(SoulClient::models);
        modBus.addListener(SoulClient::parts);
        modBus.addListener(SoulClient::renderers);
        MinecraftForge.EVENT_BUS.addListener(SoulClient::unload);
    }

    private static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            SoulJarRenderer.forget();
        }
    }

    private static void screens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(SoulContent.SOUL_SIEVE_MENU.get(), SoulSieveScreen::new);
            MenuScreens.register(SoulContent.INSPIRATRON_MENU.get(), InspiratronScreen::new);
        });
    }

    private static void models(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BrainModel.LAYER, BrainModel::create);
        event.registerLayerDefinition(InspiratronRenderer.BRINE, InspiratronRenderer::createBrine);
    }

    private static void parts(ModelEvent.RegisterAdditional event) {
        SoulSieveRenderer.GRID.register(event);
        SoulSieveRenderer.SAND.register(event);
        SoulforgeRenderer.BRINE.register(event);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SoulContent.NIGHTMARE.get(), context -> new SteedRenderer(context, "nightmare"));
        event.registerEntityRenderer(SoulContent.LOST_SOUL.get(), LostSoulRenderer::new);
        event.registerBlockEntityRenderer(SoulContent.SOUL_SIEVE_ENTITY.get(), SoulSieveRenderer::new);
        event.registerBlockEntityRenderer(SoulContent.INSPIRATRON_ENTITY.get(), context -> new InspiratronRenderer(context.getModelSet()));
        event.registerBlockEntityRenderer(SoulContent.SOULFORGE_ENTITY.get(), context -> new SoulforgeRenderer(context.getModelSet()));
        event.registerBlockEntityRenderer(SoulContent.SOUL_JAR_ENTITY.get(), SoulJarRenderer::new);
        event.registerBlockEntityRenderer(SoulContent.SOUL_BEACON_ENTITY.get(), SoulBeaconRenderer::new);
    }
}
