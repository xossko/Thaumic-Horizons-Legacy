package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.planar.EtherealShardBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;

/** The floating crystal of a synthetic node and the sparks of its aspects that circle it (Thaumic Horizons' TileEtherealShardRender). */
final class EtherealShardRenderer implements BlockEntityRenderer<EtherealShardBlockEntity> {
    /** The height of its middle. */
    private static final float MIDDLE = 0.54f;
    /** The block light a shard is always seen by. */
    private static final int OWN_LIGHT = 13;
    private static final int SPARK_ROW = 1;

    @Override
    public void render(EtherealShardBlockEntity shard, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float turned = shard.turned(partial);
        float radians = turned % 360 * Mth.DEG_TO_RAD;
        AspectList limits = shard.limits();
        int sky = shard.getLevel().getBrightness(LightLayer.SKY, shard.getBlockPos());
        int block = Math.max(OWN_LIGHT, LightTexture.block(light));
        pose.pushPose();
        pose.translate(0.5, MIDDLE + 0.1 * Mth.sin(radians), 0.5);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turned % 360));
        pose.translate(-0.5, -0.5, -0.5);
        PartModels.clear(pose, buffers, PartModels.SHARD, colour(limits), LightTexture.pack(block, sky), overlay);
        pose.popPose();
        List<Aspect> aspects = limits.aspects();
        float dist = 0.4f + 0.1f * Mth.cos(radians);
        for (int i = 0; i < aspects.size(); i++) {
            Aspect aspect = aspects.get(i);
            float at = 2 * radians + Mth.TWO_PI * i / aspects.size();
            pose.pushPose();
            pose.translate(dist * Mth.sin(at), 0.1, dist * Mth.cos(at));
            Billboard.face(pose);
            Billboard.node(pose, buffers, false, SPARK_ROW, (int) turned, 0.1f + 0.005f * shard.amount(aspect), 0, aspect.colour(), 0.9f);
            pose.popPose();
        }
        pose.popPose();
    }

    /** The mean of its aspects' colours, by how much of each it holds at most; a little lighter, as the crystal's picture is grey. */
    private static int colour(AspectList limits) {
        long red = 255;
        long green = 255;
        long blue = 255;
        long parts = 1;
        for (Aspect aspect : limits.aspects()) {
            int amount = limits.get(aspect);
            red += (long) (aspect.colour() >> 16 & 255) * amount;
            green += (long) (aspect.colour() >> 8 & 255) * amount;
            blue += (long) (aspect.colour() & 255) * amount;
            parts += amount;
        }
        return lighter(red / parts) << 16 | lighter(green / parts) << 8 | lighter(blue / parts);
    }

    private static int lighter(long channel) {
        return (int) Math.min(255, channel * 255 / 220);
    }
}
