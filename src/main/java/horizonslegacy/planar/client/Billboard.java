package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.ClientLook;

/** Glowing squares that face the camera, of pictures that Thaumic Legacy's effects are drawn with. */
final class Billboard {
    /** How long a frame of an animated picture is shown, in milliseconds. */
    private static final long FRAME = 40;
    static final int NODE_FRAMES = 32;
    /** Into how many strips a round spot is cut. */
    private static final int STRIPS = 20;

    private Billboard() {
    }

    /** The frame an animation of so many shows now; the number sets things apart that stand side by side. */
    static int frame(int frames, int apart) {
        return (int) Math.floorMod(Util.getMillis() / FRAME + apart, (long) frames);
    }

    /** Turns the pose, whose origin is the middle of the squares to come, to the camera. */
    static void face(PoseStack pose) {
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
    }

    /** A layer of an aura node, by its row of the nodes' sheet; the pose faces the camera. */
    static void node(PoseStack pose, MultiBufferSource buffers, boolean additive, int row, int frame, float half, float degrees, int colour, float alpha) {
        ClientLook look = ThaumicLegacyApi.clientLook();
        float[] cell = look.nodeCell(Math.floorMod(frame, NODE_FRAMES), row);
        square(pose, buffers.getBuffer(look.effectType(LegacyTextures.NODES, additive)), half, degrees, cell[0], cell[1], cell[2], cell[3], colour, alpha);
    }

    /** A square of a part of a picture, turned by an angle; the pose faces the camera. */
    static void square(PoseStack pose, VertexConsumer to, float half, float degrees, float u0, float v0, float u1, float v1, int colour, float alpha) {
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        if (a == 0 || half <= 0) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        Matrix4f matrix = pose.last().pose();
        corner(matrix, to, -half, -half, 0, u0, v1, colour, a, LightTexture.FULL_BRIGHT);
        corner(matrix, to, -half, half, 0, u0, v0, colour, a, LightTexture.FULL_BRIGHT);
        corner(matrix, to, half, half, 0, u1, v0, colour, a, LightTexture.FULL_BRIGHT);
        corner(matrix, to, half, -half, 0, u1, v1, colour, a, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** A round spot that shows nothing itself and hides what is drawn behind it later; the pose faces the camera. */
    static void hiding(PoseStack pose, MultiBufferSource buffers, float radius) {
        VertexConsumer to = buffers.getBuffer(RenderType.waterMask());
        Matrix4f matrix = pose.last().pose();
        for (int strip = 0; strip < STRIPS; strip++) {
            float left = -Mth.cos(Mth.PI * strip / STRIPS) * radius;
            float right = -Mth.cos(Mth.PI * (strip + 1) / STRIPS) * radius;
            float leftHeight = Mth.sin(Mth.PI * strip / STRIPS) * radius;
            float rightHeight = Mth.sin(Mth.PI * (strip + 1) / STRIPS) * radius;
            to.vertex(matrix, left, -leftHeight, 0).endVertex();
            to.vertex(matrix, left, leftHeight, 0).endVertex();
            to.vertex(matrix, right, rightHeight, 0).endVertex();
            to.vertex(matrix, right, -rightHeight, 0).endVertex();
        }
    }

    static void corner(Matrix4f matrix, VertexConsumer to, float x, float y, float z, float u, float v, int colour, int alpha, int light) {
        to.vertex(matrix, x, y, z).color(colour >> 16 & 255, colour >> 8 & 255, colour & 255, alpha).uv(u, v).uv2(light).endVertex();
    }
}
