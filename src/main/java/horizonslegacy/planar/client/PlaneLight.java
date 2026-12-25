package horizonslegacy.planar.client;

import horizonslegacy.planar.PlanarContent;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.event.TickEvent;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * The dim light of the pocket planes under a shader pack. A pack does not know the light that a dimension has of its own and shows a world
 * without a sky as a cave, so there everything is drawn as if at least this much light fell on it. The light itself is as it was: what
 * grows, spawns or tells the light level finds the true one.
 */
public final class PlaneLight {
    /** As bright under a pack as the planes are without one; lamps, lava and the vortex still outshine it. */
    private static final int BLOCK = 11;
    /** Read by the threads that build chunk sections as well. */
    private static volatile boolean needed;
    @Nullable
    private static ClientLevel level;

    private PlaneLight() {
    }

    /** The light to draw by at a place where that much was read. */
    public static int floor(LightLayer layer, int read) {
        return needed && layer == LightLayer.BLOCK ? Math.max(read, BLOCK) : read;
    }

    /** The same for both kinds of light packed together. */
    public static int floor(int packed) {
        return needed ? LightTexture.pack(floor(LightLayer.BLOCK, LightTexture.block(packed)), LightTexture.sky(packed)) : packed;
    }

    /** Before each frame; what is built already is built anew when a pack comes or goes in the middle of a plane. */
    static void look(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        boolean now = game.level != null && game.level.dimension() == PlanarContent.POCKET_PLANE && ThaumicLegacyApi.clientLook().shaderPackInUse();
        boolean stayed = game.level == level;
        level = game.level;
        if (now != needed) {
            needed = now;
            if (stayed && level != null) {
                game.levelRenderer.allChanged();
            }
        }
    }
}
