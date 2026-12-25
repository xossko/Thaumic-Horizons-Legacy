package horizonslegacy.vat.client;

import net.minecraft.client.Minecraft;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;

/** What the player at this client knows. */
public final class ClientKnowledge {
    private ClientKnowledge() {
    }

    public static boolean knows(Aspect aspect) {
        Minecraft game = Minecraft.getInstance();
        return game.player != null && ThaumicLegacyApi.aspects().discovered(game.player, aspect);
    }
}
