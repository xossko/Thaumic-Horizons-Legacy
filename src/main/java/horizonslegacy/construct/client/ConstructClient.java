package horizonslegacy.construct.client;

import horizonslegacy.construct.AnimatedGolemItem;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.construct.ThaumiumBoat;
import horizonslegacy.core.client.Retextured;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The area's renderers, screens and keys. */
public final class ConstructClient {
    private static final String[] DYNAMOS = {"vis_dynamo", "essentia_dynamo"};

    private ConstructClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ConstructClient::setup);
        modBus.addListener(ConstructClient::parts);
        modBus.addListener(ConstructClient::renderers);
        modBus.addListener(ConstructClient::itemColours);
        modBus.addListener((ModelEvent.BakingCompleted event) -> GolemSkins.forget());
        MinecraftForge.EVENT_BUS.addListener(ConstructClient::noFireInTheBoat);
    }

    /** The thaumium boat keeps the flames off its rider: nor do they fill the rider's sight. */
    private static void noFireInTheBoat(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && event.getPlayer().getVehicle() instanceof ThaumiumBoat) {
            event.setCanceled(true);
        }
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ConstructContent.VIS_DYNAMO_MENU.get(), VisDynamoScreen::new));
    }

    /** The models no block state names. */
    private static void parts(ModelEvent.RegisterAdditional event) {
        for (String dynamo : DYNAMOS) {
            event.register(DynamoRenderer.ring(dynamo));
            event.register(DynamoRenderer.innerRing(dynamo));
        }
    }

    /** A golem in the hand has the colour its block has on maps; one of the void is black. */
    private static void itemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            BlockState body = AnimatedGolemItem.body(stack);
            int colour = body.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
            return colour == 0 && !body.isAir() ? 0xFFFFFF : colour;
        }, ConstructContent.ANIMATED_GOLEM.get());
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ConstructContent.VIS_DYNAMO_ENTITY.get(), context -> new DynamoRenderer("vis_dynamo"));
        event.registerBlockEntityRenderer(ConstructContent.ESSENTIA_DYNAMO_ENTITY.get(), context -> new DynamoRenderer("essentia_dynamo"));
        event.registerEntityRenderer(ConstructContent.PRIMED_ALCHEMITE.get(), AlchemiteRenderer::new);
        event.registerEntityRenderer(ConstructContent.INCUBATED_EGG_ENTITY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ConstructContent.ANIMATED_GOLEM_ENTITY.get(), GolemLook.coreless());
        GolemLook.working();
        event.registerEntityRenderer(ConstructContent.GREATWOOD_BOAT_ENTITY.get(), Retextured.boat("boatgreatwood"));
        event.registerEntityRenderer(ConstructContent.THAUMIUM_BOAT_ENTITY.get(), Retextured.boat("boatthaumium"));
    }
}
