package horizonslegacy.vat.client;

import horizonslegacy.core.client.Retextured;
import horizonslegacy.vat.VatCasingBlock;
import horizonslegacy.vat.VatContent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The area's renderers, screens and keys. */
public final class VatClient {
    /**
     * The casing is lit in full and tinted with the dim light it has of itself, so it looks the same by day and by night. Not under a
     * shader pack, which takes such a light for a lamp close by and leaves out the sun and the shadows on it: there the world lights it,
     * and it keeps the warm hue alone.
     */
    private static final int CASING_LIGHT = 0x786448;
    private static final int CASING_HUE = 0xFFD499;

    private VatClient() {
    }

    public static void register(IEventBus modBus) {
        VatCasingBlock.ownLight = VatClient::casingLitByItself;
        modBus.addListener(VatClient::renderers);
        modBus.addListener(VatClient::layers);
        modBus.addListener(VatClient::models);
        modBus.addListener(VatClient::colours);
        modBus.addListener(VatClient::screens);
        modBus.addListener(VatKeys::register);
        modBus.addListener(VatItemLooks::colours);
        MinecraftForge.EVENT_BUS.addListener(VatKeys::tick);
        MinecraftForge.EVENT_BUS.addListener(VatWalls::draw);
        MinecraftForge.EVENT_BUS.addListener(VatView::fogColour);
        MinecraftForge.EVENT_BUS.addListener(VatView::fog);
        MinecraftForge.EVENT_BUS.addListener(VatView::overlay);
    }

    private static void screens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(VatContent.VAT_MENU.get(), VatScreen::new);
            MenuScreens.register(VatContent.SEROCONVERTER_MENU.get(), SeroconverterScreen::new);
            MenuScreens.register(VatContent.MORPHIC_FINGERS_MENU.get(), MorphicFingersScreen::new);
            MenuScreens.register(VatContent.INJECTOR_MENU.get(), InjectorScreen::new);
        });
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BodyModel.LAYER, BodyModel::layer);
        event.registerLayerDefinition(SyringeModel.LAYER, SyringeModel::layer);
        event.registerLayerDefinition(InjectorItemRenderer.LAYER, InjectorItemRenderer::layer);
        event.registerLayerDefinition(FamiliarRenderer.HAT, FamiliarRenderer::createHat);
    }

    private static void models(ModelEvent.RegisterAdditional event) {
        event.register(MatrixRenderer.CUBE);
        event.register(MatrixRenderer.GLOW);
        VatWalls.register(event);
    }

    private static boolean casingLitByItself() {
        return !ThaumicLegacyApi.clientLook().shaderPackInUse();
    }

    private static void colours(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, layer) -> casingLitByItself() ? CASING_LIGHT : CASING_HUE, VatContent.VAT_CASING.get());
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(VatContent.CHROMATIC_SHEEP.get(), ChromaticSheepRenderer::new);
        event.registerEntityRenderer(VatContent.SELF_SHEARING_SHEEP.get(), SheepRenderer::new);
        event.registerEntityRenderer(VatContent.GUARDIAN_PANTHER.get(), PantherRenderer::new);
        event.registerEntityRenderer(VatContent.GRAVEKEEPER.get(), Retextured.cat(Retextured.texture("gravekeeper")));
        event.registerEntityRenderer(VatContent.FAMILIAR.get(), FamiliarRenderer::new);
        event.registerEntityRenderer(VatContent.CHOCOLATE_COW.get(), Retextured.cow("chocolatecow"));
        event.registerEntityRenderer(VatContent.SCHOLARS_CHICKEN.get(), Retextured.chicken("scholarchicken"));
        event.registerEntityRenderer(VatContent.GOLDEN_CHICKEN.get(), Retextured.chicken("goldchicken"));
        event.registerEntityRenderer(VatContent.ORE_BOAR.get(), Retextured.pig("oreboar"));
        event.registerEntityRenderer(VatContent.TAINTFEEDER.get(), TaintfeederRenderer::new);
        event.registerEntityRenderer(VatContent.ENDERSTEED.get(), context -> new SteedRenderer(context, "endersteed"));
        event.registerEntityRenderer(VatContent.SEAWOLF.get(), Retextured.wolf("seawolf"));
        event.registerEntityRenderer(VatContent.NETHER_HOUND.get(), Retextured.wolf("netherhound"));
        event.registerEntityRenderer(VatContent.LUNAR_WOLF.get(), LunarWolfRenderer::new);
        event.registerEntityRenderer(VatContent.UNDEAD_HORSE.get(), Retextured.horse(new ResourceLocation("textures/entity/horse/horse_zombie.png")));
        event.registerEntityRenderer(VatContent.UNDEAD_SKELETAL_HORSE.get(), Retextured.horse(new ResourceLocation("textures/entity/horse/horse_skeleton.png")));
        event.registerEntityRenderer(VatContent.SHEEDER.get(), SheederRenderer::new);
        event.registerEntityRenderer(VatContent.HOUND_EMBER.get(), HoundEmberRenderer::new);
        event.registerEntityRenderer(VatContent.SYRINGE.get(), SyringeRenderer::new);
        event.registerEntityRenderer(VatContent.BLAST_PHIAL_ENTITY.get(), ThrownItemRenderer::new);
        event.registerBlockEntityRenderer(VatContent.VAT.get(), VatRenderer::new);
        event.registerBlockEntityRenderer(VatContent.MODIFIED_RUNIC_MATRIX_ENTITY.get(), MatrixRenderer::new);
        event.registerBlockEntityRenderer(VatContent.SEROCONVERTER_ENTITY.get(), SeroconverterRenderer::new);
    }
}
