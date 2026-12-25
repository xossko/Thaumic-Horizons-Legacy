package horizonslegacy;

import com.mojang.logging.LogUtils;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.construct.client.ConstructClient;
import horizonslegacy.core.ConfigCondition;
import horizonslegacy.core.HorizonsConfig;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.core.HorizonsTab;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.focus.client.FocusClient;
import horizonslegacy.planar.PlanarContent;
import horizonslegacy.planar.client.PlanarClient;
import horizonslegacy.soul.SoulContent;
import horizonslegacy.soul.client.SoulClient;
import horizonslegacy.vat.VatContent;
import horizonslegacy.vat.client.VatClient;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/** Thaumic Horizons Legacy: Kentington's Thaumic Horizons (Thaumcraft 4 addon, 1.7.10) as an addon to Thaumic Legacy. */
@Mod(HorizonsLegacy.MODID)
public final class HorizonsLegacy {
    public static final String MODID = "horizonslegacy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HorizonsLegacy() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        HorizonsConfig.register();
        ConfigCondition.register(modBus);
        VatContent.register(modBus);
        SoulContent.register(modBus);
        FocusContent.register(modBus);
        PlanarContent.register(modBus);
        ConstructContent.register(modBus);
        HorizonsTab.register(modBus);
        HorizonsNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.register(modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    /** Loaded on a client only: the areas' client classes name client types. */
    private static final class Client {
        private static void register(IEventBus modBus) {
            VatClient.register(modBus);
            SoulClient.register(modBus);
            FocusClient.register(modBus);
            PlanarClient.register(modBus);
            ConstructClient.register(modBus);
        }
    }
}
