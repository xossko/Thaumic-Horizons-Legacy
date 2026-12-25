package horizonslegacy.construct.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.construct.DynamoBlockEntity;
import horizonslegacy.construct.DynamoRings;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The rings of a dynamo over its base (the block's own model), and the lightning between them while it runs. */
final class DynamoRenderer implements BlockEntityRenderer<DynamoBlockEntity> {
    private static final float LOW = 0.2f;
    private static final float LIGHTNING = 0.2f;
    private static final int LIGHTNING_ALPHA = 230;
    private static final int FRAMES = 16;
    private static final int FRAME_MILLIS = 40;

    private final ResourceLocation ring;
    private final ResourceLocation innerRing;

    /** @param dynamo the block's id, which its two ring models begin with */
    DynamoRenderer(String dynamo) {
        ring = ring(dynamo);
        innerRing = innerRing(dynamo);
    }

    static ResourceLocation ring(String dynamo) {
        return HorizonsLegacy.id("block/part/" + dynamo + "_ring");
    }

    static ResourceLocation innerRing(String dynamo) {
        return HorizonsLegacy.id("block/part/" + dynamo + "_ring_inner");
    }

    @Override
    public void render(DynamoBlockEntity dynamo, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        DynamoRings rings = dynamo.rings();
        float tilt = rings.tilt(partial);
        pose.pushPose();
        pose.translate(0.5f, LOW + rings.rise(partial), 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(rings.turn(partial)));
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        part(ring, pose, buffers, light, overlay);
        pose.mulPose(Axis.XP.rotationDegrees(-2f * tilt));
        part(innerRing, pose, buffers, light, overlay);
        pose.popPose();
        if (dynamo.running() && rings.up()) {
            lightning(dynamo, pose, buffers);
        }
    }

    /** A model of one block's size round the origin. */
    private static void part(ResourceLocation id, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getModelManager().getModel(id);
        pose.pushPose();
        pose.translate(-0.5f, -0.5f, -0.5f);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1f, 1f, 1f, light,
                overlay, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
    }

    private static void lightning(DynamoBlockEntity dynamo, PoseStack pose, MultiBufferSource buffers) {
        int frame = Math.floorMod(Util.getMillis() / FRAME_MILLIS + dynamo.getBlockPos().getX(), FRAMES);
        float left = frame / (float) FRAMES;
        float right = (frame + 1) / (float) FRAMES;
        int red = FastColor.ARGB32.red(dynamo.glow());
        int green = FastColor.ARGB32.green(dynamo.glow());
        int blue = FastColor.ARGB32.blue(dynamo.glow());
        VertexConsumer light = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(LegacyTextures.LIGHTNING_RING_SIDE, true));
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        Matrix4f place = pose.last().pose();
        light.vertex(place, -LIGHTNING, -LIGHTNING, 0).color(red, green, blue, LIGHTNING_ALPHA).uv(left, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        light.vertex(place, -LIGHTNING, LIGHTNING, 0).color(red, green, blue, LIGHTNING_ALPHA).uv(left, 0).uv2(LightTexture.FULL_BRIGHT).endVertex();
        light.vertex(place, LIGHTNING, LIGHTNING, 0).color(red, green, blue, LIGHTNING_ALPHA).uv(right, 0).uv2(LightTexture.FULL_BRIGHT).endVertex();
        light.vertex(place, LIGHTNING, -LIGHTNING, 0).color(red, green, blue, LIGHTNING_ALPHA).uv(right, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        pose.popPose();
    }
}
