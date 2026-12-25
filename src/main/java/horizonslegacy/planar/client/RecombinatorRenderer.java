package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import horizonslegacy.planar.RecombinatorBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The pearl that dances between the recombinator's arms, its lightning and its beam into the node (Thaumic Horizons' TileRecombinatorRender). */
final class RecombinatorRenderer implements BlockEntityRenderer<RecombinatorBlockEntity> {
    private static final int RING_FRAMES = 16;
    private static final float RING = 0.75f;
    /** Where the beam leaves the nozzle and where it ends, from the machine's floor; half its width at the nozzle. */
    private static final float NOZZLE = 0.1f;
    private static final float NODE = -0.5f;
    private static final float WIDTH = 0.075f;
    private static final int RIBBONS = 3;

    @Override
    public void render(RecombinatorBlockEntity recombinator, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float count = recombinator.active() ? recombinator.count() + partial : Math.max(0, recombinator.count() - partial);
        float sway = Mth.sin(count / 8);
        pose.pushPose();
        pose.translate(0, sway * 2 / 16, 0);
        PartModels.solid(pose, buffers, PartModels.PEARL, 0xFFFFFF, light, overlay);
        pose.popPose();
        if (!recombinator.active()) {
            return;
        }
        float strength = Math.min(1, recombinator.count() / 10f);
        pose.pushPose();
        pose.translate(0.5, 0.5 + 0.1 * sway, 0.5);
        Billboard.face(pose);
        int frame = Billboard.frame(RING_FRAMES, recombinator.getBlockPos().getX());
        VertexConsumer ring = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(LegacyTextures.LIGHTNING_RING_SIDE, false));
        Billboard.square(pose, ring, RING, 0, frame / (float) RING_FRAMES, 0, (frame + 1) / (float) RING_FRAMES, 1, 0xFFFFFF, 0.9f * strength);
        pose.popPose();
        Level level = recombinator.getLevel();
        BlockPos below = recombinator.getBlockPos().below();
        if (ThaumicLegacyApi.nodes().at(level, below) != null) {
            beam(pose, buffers, (level.getGameTime() % 24000 + partial) * 0.05f, strength);
        }
    }

    /** A needle of white light down into the node: ribbons round its line, each a white one in a wider glow. */
    private static void beam(PoseStack pose, MultiBufferSource buffers, float along, float strength) {
        VertexConsumer to = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(LegacyTextures.BEAM1, true));
        int alpha = (int) (255 * strength);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(along * 90 % 360));
        for (int ribbon = 0; ribbon < RIBBONS; ribbon++) {
            Matrix4f matrix = pose.last().pose();
            for (int layer = 1; layer <= 2; layer++) {
                float wide = WIDTH * layer;
                float narrow = wide * 0.1f;
                Billboard.corner(matrix, to, -narrow, NODE, 0, 0, along, 0xFFFFFF, alpha, LightTexture.FULL_BRIGHT);
                Billboard.corner(matrix, to, -wide, NOZZLE, 0, 0, along + 0.6f, 0xFFFFFF, alpha, LightTexture.FULL_BRIGHT);
                Billboard.corner(matrix, to, wide, NOZZLE, 0, 1, along + 0.6f, 0xFFFFFF, alpha, LightTexture.FULL_BRIGHT);
                Billboard.corner(matrix, to, narrow, NODE, 0, 1, along, 0xFFFFFF, alpha, LightTexture.FULL_BRIGHT);
            }
            pose.mulPose(Axis.YP.rotationDegrees(180f / RIBBONS));
        }
        pose.popPose();
    }
}
