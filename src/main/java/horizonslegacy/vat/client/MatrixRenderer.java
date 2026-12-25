package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.ModifiedRunicMatrixBlockEntity;
import horizonslegacy.vat.VatBlockEntity;
import horizonslegacy.vat.VatMode;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * The matrix on a vat: eight cubes that lie still, and turn, part and glow while it works, with rays of light out of it (Thaumic Horizons'
 * TileVatMatrixRender).
 */
final class MatrixRenderer implements BlockEntityRenderer<ModifiedRunicMatrixBlockEntity> {
    static final ResourceLocation CUBE = HorizonsLegacy.id("block/part/modified_runic_matrix_cube");
    static final ResourceLocation GLOW = HorizonsLegacy.id("block/part/modified_runic_matrix_glow");
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final float CUBE_SIZE = 0.45f;

    MatrixRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ModifiedRunicMatrixBlockEntity matrix, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (matrix.getLevel() == null || Minecraft.getInstance().player == null) {
            return;
        }
        VatBlockEntity vat = matrix.getLevel().getBlockEntity(matrix.getBlockPos().below()) instanceof VatBlockEntity below ? below : null;
        float awake = vat == null ? 0 : vat.show().awake(partialTick);
        float halo = vat == null ? 0 : vat.show().halo();
        float unrest = vat == null ? 1 : Mth.clamp(1 + vat.instability() * 0.66f * halo, 1, 6);
        float time = Minecraft.getInstance().player.tickCount + partialTick;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time % 360 * awake));
        // not the blocks' own sheet: that one is drawn at the end of the frame, over the glow
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        for (int cube = 0; cube < 8; cube++) {
            place(pose, cube, time, awake, unrest);
            Quads.solid(CUBE, pose, solid, light);
            pose.popPose();
        }
        if (awake > 0) {
            VertexConsumer glow = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(InventoryMenu.BLOCK_ATLAS, true));
            for (int cube = 0; cube < 8; cube++) {
                place(pose, cube, time, awake, unrest);
                float beat = Mth.sin((time + (cube >> 2) * 2 + (cube >> 1 & 1) * 3 + (cube & 1) * 4) / 4) * 0.1f + 0.2f;
                Quads.clear(GLOW, pose, glow, 0.8f, 0.1f, 1f, beat * awake, LightTexture.FULL_BRIGHT, side -> true);
                pose.popPose();
            }
        }
        pose.popPose();
        if (halo > 0 && vat.mode() == VatMode.INFUSING) {
            rays(pose, buffers, vat.show().working(partialTick), halo);
        }
        pose.popPose();
    }

    /** Pushes the pose of one of the eight cubes, each turned its own way. */
    private static void place(PoseStack pose, int cube, float time, float awake, float unrest) {
        int a = cube >> 2;
        int b = cube >> 1 & 1;
        int c = cube & 1;
        pose.pushPose();
        pose.translate(at(a, 15, time, awake, unrest), at(b, 14, time, awake, unrest), at(c, 13, time, awake, unrest));
        pose.mulPose(Axis.XP.rotationDegrees(90 * a));
        pose.mulPose(Axis.YP.rotationDegrees(90 * b));
        pose.mulPose(Axis.ZP.rotationDegrees(90 * c));
        pose.scale(CUBE_SIZE, CUBE_SIZE, CUBE_SIZE);
        pose.translate(-0.5, -0.5, -0.5);
    }

    private static float at(int side, float slowness, float time, float awake, float unrest) {
        return (side - 0.5f) / 2 + Mth.sin((time + side * 10) / (slowness - unrest / 2)) * 0.01f * awake * unrest;
    }

    private static void rays(PoseStack pose, MultiBufferSource buffers, float working, float halo) {
        VertexConsumer light = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(WHITE, true));
        Random random = new Random(245);
        int count = Minecraft.useFancyGraphics() ? 20 : 10;
        pose.pushPose();
        for (int i = 0; i < count; i++) {
            pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360 + working / 500 * 360));
            float length = (random.nextFloat() * 20 + 5) / 20 * halo;
            float width = (random.nextFloat() * 2 + 1) / 20 * halo;
            float[][] ends = {{-0.866f * width, -0.5f * width}, {0.866f * width, -0.5f * width}, {0, width}};
            Matrix4f at = pose.last().pose();
            for (int side = 0; side < 3; side++) {
                float[] one = ends[side];
                float[] other = ends[(side + 1) % 3];
                root(light, at);
                tip(light, at, one[0], length, one[1]);
                tip(light, at, other[0], length, other[1]);
                root(light, at);
            }
        }
        pose.popPose();
    }

    private static void root(VertexConsumer light, Matrix4f at) {
        light.vertex(at, 0, 0, 0).color(1f, 1f, 1f, 1f).uv(0.5f, 0.5f).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    private static void tip(VertexConsumer light, Matrix4f at, float x, float y, float z) {
        light.vertex(at, x, y, z).color(0.8f, 0f, 1f, 0f).uv(0.5f, 0.5f).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
