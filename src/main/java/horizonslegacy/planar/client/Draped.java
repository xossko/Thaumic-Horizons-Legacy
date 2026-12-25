package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.ClientLook;

/**
 * Glowing round pictures that face the camera and that the floor under them does not cut: what of them would lie under the floor is
 * drawn on it, nearer to the eye on the same line of sight, so on the screen the picture stays whole.
 */
final class Draped {
    /** Into how many parts each way a square is cut that the floor bends. */
    private static final int PARTS = 16;

    private final PoseStack pose;
    private final MultiBufferSource buffers;
    /** Which way is up for the pose, and how high the floor lies over the eye that way. */
    private final Vector3f up;
    private final float floor;
    /** The corner being drawn. */
    private final Vector3f at = new Vector3f();

    /** The pose is still that of the level: its origin is the eye, its axes the world's. */
    Draped(PoseStack pose, MultiBufferSource buffers, double floorOverEye) {
        this.pose = pose;
        this.buffers = buffers;
        up = pose.last().pose().transformDirection(new Vector3f(0, 1, 0));
        floor = (float) floorOverEye;
    }

    /** A layer of an aura node, by its row of the nodes' sheet; the pose faces the camera. */
    void node(boolean additive, int row, int frame, float half, float degrees, int colour, float alpha) {
        float[] cell = ThaumicLegacyApi.clientLook().nodeCell(Math.floorMod(frame, Billboard.NODE_FRAMES), row);
        picture(LegacyTextures.NODES, additive, half, degrees, cell[0], cell[1], cell[2], cell[3], colour, alpha);
    }

    /** A part of a picture, turned by an angle; the pose faces the camera. */
    void picture(ResourceLocation picture, boolean additive, float half, float degrees, float u0, float v0, float u1, float v1, int colour, float alpha) {
        int a = Math.round(Mth.clamp(alpha, 0, 1) * 255);
        if (a == 0 || half <= 0) {
            return;
        }
        ClientLook look = ThaumicLegacyApi.clientLook();
        if (!additive) {
            // a batch's squares are sorted by their distance, which would mix the parts of two layers: another type ends it
            buffers.getBuffer(look.effectType(picture, true));
        }
        VertexConsumer to = buffers.getBuffer(look.effectType(picture, additive));
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        Matrix4f matrix = pose.last().pose();
        boolean bent = cut(matrix, half);
        int parts = bent ? PARTS : 1;
        for (int row = 0; row < parts; row++) {
            for (int column = 0; column < parts; column++) {
                for (int corner = 0; corner < 4; corner++) {
                    float across = (float) (column + (corner >> 1)) / parts;
                    float along = (float) (row + (corner + 1 >> 1 & 1)) / parts;
                    matrix.transformPosition(at.set((across * 2 - 1) * half, (along * 2 - 1) * half, 0));
                    float height = up.dot(at);
                    if (bent && height < floor) {
                        at.mul(floor / height);
                    }
                    to.vertex(at.x, at.y, at.z).color(colour >> 16 & 255, colour >> 8 & 255, colour & 255, a)
                            .uv(Mth.lerp(across, u0, u1), Mth.lerp(along, v1, v0)).uv2(LightTexture.FULL_BRIGHT).endVertex();
                }
            }
        }
        pose.popPose();
    }

    /** Whether some of the round picture lies under a floor that the eye sees from above. */
    private boolean cut(Matrix4f matrix, float half) {
        float across = up.dot(matrix.m00(), matrix.m01(), matrix.m02());
        float along = up.dot(matrix.m10(), matrix.m11(), matrix.m12());
        return floor < 0 && up.dot(matrix.m30(), matrix.m31(), matrix.m32()) - half * Mth.sqrt(across * across + along * along) < floor;
    }
}
