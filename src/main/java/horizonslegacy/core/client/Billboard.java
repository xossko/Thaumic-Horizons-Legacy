package horizonslegacy.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.ClientLook;

/** Pictures of light that always face the camera, drawn as Thaumic Legacy draws its own. */
public final class Billboard {
    /** The frames of a row of the nodes' sheet. */
    private static final int NODE_FRAMES = 32;

    private Billboard() {
    }

    /** Draws a part of a picture round the pose's origin; half is half its side in blocks, colour an RGB one. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, ResourceLocation picture, float u0, float v0, float u1, float v1, float half, int colour,
            float alpha, boolean additive) {
        VertexConsumer glow = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(picture, additive));
        int a = Math.round(alpha * 255);
        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        Matrix4f at = pose.last().pose();
        corner(glow, at, -half, -half, u0, v1, colour, a);
        corner(glow, at, -half, half, u0, v0, colour, a);
        corner(glow, at, half, half, u1, v0, colour, a);
        corner(glow, at, half, -half, u1, v1, colour, a);
        pose.popPose();
    }

    private static void corner(VertexConsumer glow, Matrix4f at, float x, float y, float u, float v, int colour, int alpha) {
        glow.vertex(at, x, y, 0).color(colour >> 16 & 255, colour >> 8 & 255, colour & 255, alpha).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    /** One frame of a picture whose frames lie side by side; additive: light added to what is behind it, else laid over it. */
    public static void frame(PoseStack pose, MultiBufferSource buffers, ResourceLocation picture, int frame, int frames, float half, int colour, float alpha,
            boolean additive) {
        draw(pose, buffers, picture, frame / (float) frames, 0, (frame + 1) / (float) frames, 1, half, colour, alpha, additive);
    }

    /** A layer of an aura node, one frame a tick. */
    public static void node(PoseStack pose, MultiBufferSource buffers, int row, int tick, float half, int colour, float alpha) {
        ClientLook look = ThaumicLegacyApi.clientLook();
        float[] cell = look.nodeCell(Math.floorMod(tick, NODE_FRAMES), row);
        draw(pose, buffers, LegacyTextures.NODES, cell[0], cell[1], cell[2], cell[3], half, colour, alpha, true);
    }
}
