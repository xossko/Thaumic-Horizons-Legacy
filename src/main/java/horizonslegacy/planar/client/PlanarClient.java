package horizonslegacy.planar.client;

import horizonslegacy.core.client.Retextured;
import horizonslegacy.planar.PlanarContent;
import horizonslegacy.planar.PlanarKeystoneItem;
import horizonslegacy.planar.PlanarVortexBlockEntity;
import horizonslegacy.planar.RainState;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** The area's renderers, screens and keys. */
public final class PlanarClient {
    private PlanarClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(PlanarClient::renderers);
        modBus.addListener(PartModels::register);
        modBus.addListener(PlanarClient::itemColours);
        modBus.addListener(PlanarClient::skies);
        MinecraftForge.EVENT_BUS.addListener(PlanarClient::stage);
        MinecraftForge.EVENT_BUS.addListener(CloudRain::draw);
        MinecraftForge.EVENT_BUS.addListener(PlanarClient::tick);
        MinecraftForge.EVENT_BUS.addListener(PlaneLight::look);
        MinecraftForge.EVENT_BUS.addListener(PlanarClient::unload);
        MinecraftForge.EVENT_BUS.addListener(PlanarClient::logout);
        PlanarVortexBlockEntity.view = VortexView::tick;
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PlanarContent.MEAT_SLIME.get(), Retextured.slime("meatslime"));
        event.registerEntityRenderer(PlanarContent.MERCURIAL_SLIME.get(), Retextured.slime("mercurialslime"));
        event.registerEntityRenderer(PlanarContent.VOLT_SLIME.get(), Retextured.slime("voltslime"));
        event.registerEntityRenderer(PlanarContent.MEDSLIME.get(), Retextured.slime("medslime"));
        event.registerEntityRenderer(PlanarContent.FINITE_LIGHTNING_BOLT.get(), FiniteBoltRenderer::new);
        event.registerBlockEntityRenderer(PlanarContent.TRANSDUCTION_AMPLIFIER_ENTITY.get(), context -> new TransductionAmplifierRenderer());
        event.registerBlockEntityRenderer(PlanarContent.RECOMBINATOR_ENTITY.get(), context -> new RecombinatorRenderer());
        event.registerBlockEntityRenderer(PlanarContent.NODE_MONITOR_ENTITY.get(), context -> new NodeMonitorRenderer());
        event.registerBlockEntityRenderer(PlanarContent.KEYSTONE_RECEPTACLE_ENTITY.get(), context -> new KeystoneReceptacleRenderer());
        event.registerBlockEntityRenderer(PlanarContent.VORTEX_ATTENUATOR_ENTITY.get(), context -> new VortexAttenuatorRenderer());
        event.registerBlockEntityRenderer(PlanarContent.ETHEREAL_SHARD_ENTITY.get(), context -> new EtherealShardRenderer());
        event.registerBlockEntityRenderer(PlanarContent.CLOUD_ENTITY.get(), context -> new CloudRain());
    }

    private static void itemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> PlanarKeystoneItem.colour(stack), PlanarContent.PLANAR_KEYSTONE.get());
    }

    private static void skies(RegisterDimensionSpecialEffectsEvent event) {
        event.register(PlanarContent.POCKET_PLANE.location(), new PlaneSky());
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            CloudRain.tick();
            VoidClouds.tick();
        }
    }

    /** The attenuators' beams and rings lie over the vortices they hold. */
    private static void stage(RenderLevelStageEvent event) {
        VortexView.draw(event);
        VortexAttenuatorRenderer.draw(event);
        VortexView.hide(event);
    }

    private static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            VortexView.forget();
            CloudRain.forget();
            VoidClouds.forget();
        }
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        RainState.forget();
    }
}
