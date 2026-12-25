package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.client.Billboard;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** The light a soul is seen as. */
final class SoulLight {
    static final ResourceLocation TEXTURE = HorizonsLegacy.id("textures/misc/soul.png");
    static final int FRAMES = 16;
    private static final long FRAME = 40;
    private static final int WHITE = 0xFFFFFF;

    private SoulLight() {
    }

    /** Frames of the light since the game began. */
    static long frames() {
        return Util.getMillis() / FRAME;
    }

    /** A captured soul at the pose's origin: its picture, which keeps its colour before anything bright, and a glow over it. */
    static void small(PoseStack pose, MultiBufferSource buffers) {
        layer(pose, buffers, false, 0, 1f, 1f);
        layer(pose, buffers, true, 0, 1f, 1f);
    }

    /**
     * The picture or the glow of a captured soul, so many frames ahead, so large and so bright. Where there are many, the pictures of all
     * come before the glows of all: each change from one to the other is a draw call.
     */
    static void layer(PoseStack pose, MultiBufferSource buffers, boolean glow, int ahead, float size, float strength) {
        int frame = (int) ((frames() + ahead) % FRAMES);
        Billboard.frame(pose, buffers, TEXTURE, frame, FRAMES, (glow ? 0.12f : 0.1f) * size, WHITE, (glow ? 0.6f : 0.9f) * strength, glow);
    }

    /** A soul that is free. */
    static void free(PoseStack pose, MultiBufferSource buffers, int tick) {
        Billboard.frame(pose, buffers, TEXTURE, Math.floorMod(tick, FRAMES), FRAMES, 0.25f, WHITE, 1f, true);
    }
}
