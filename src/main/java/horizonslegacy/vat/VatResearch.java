package horizonslegacy.vat;

import horizonslegacy.vat.client.ClientKnowledge;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.loading.FMLEnvironment;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;

/** The research entries the vat itself asks for; an infusion's own is in its recipe. */
public final class VatResearch {
    /** Builds the vat. */
    public static final String CURATIVE_VAT = "healingVat";
    /** Opens the vat's places for a sample and for nutrients. */
    public static final String INCARNATION = "incarnationVat";

    private VatResearch() {
    }

    public static boolean known(Player player, String research) {
        return ThaumicLegacyApi.knowledge().isComplete(player, research);
    }

    /** For a tooltip: whether the player at this client knows the aspect. */
    static boolean isAspectKnown(Aspect aspect) {
        return !FMLEnvironment.dist.isClient() || ClientKnowledge.knows(aspect);
    }
}
