package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.core.client.Billboard;
import horizonslegacy.core.client.PartModel;
import horizonslegacy.soul.SoulforgeBlockEntity;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import thaumiclegacy.api.LegacyTextures;

/** Two brains that turn in the soulforge's brine, lightning on its pillars and the souls it holds (Thaumic Horizons' TileSoulforgeRender). */
class SoulforgeRenderer implements BlockEntityRenderer<SoulforgeBlockEntity> {
    static final PartModel BRINE = PartModel.of("soulforge_brine");
    private static final int RING_FRAMES = 16;
    private static final int WHITE = 0xFFFFFF;
    /** The pillars' places from the edge, and how high the lightning is. */
    private static final double PILLAR = 0.025;
    private static final double PILLAR_TOP = 0.75;
    /** The souls circle midway between the plug and the lid, where the lid does not hide them from above. */
    private static final double SOULS = 0.75;
    /** Two panes of glass dim them. */
    private static final float BRIGHTER = 1.1f;

    private final BrainModel brain;

    SoulforgeRenderer(EntityModelSet models) {
        brain = new BrainModel(models.bakeLayer(BrainModel.LAYER));
    }

    @Override
    public void render(SoulforgeBlockEntity forge, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        brains(forge.turn(partialTick), pose, buffers, light);
        BRINE.draw(forge, pose, buffers, overlay);
        long frame = SoulLight.frames();
        if (forge.working()) {
            for (int corner = 0; corner < 4; corner++) {
                pose.pushPose();
                pose.translate((corner & 1) == 0 ? PILLAR : 1 - PILLAR, PILLAR_TOP, (corner & 2) == 0 ? PILLAR : 1 - PILLAR);
                Billboard.frame(pose, buffers, LegacyTextures.LIGHTNING_RING_SIDE, (int) ((frame + 5 * corner) % RING_FRAMES), RING_FRAMES, 0.2f, WHITE, 0.9f, false);
                pose.popPose();
            }
        }
        float turn = frame % 360 * Mth.DEG_TO_RAD;
        double far = 0.1 + 0.1 * Mth.cos(turn);
        for (int i = 0; i < 2 * forge.souls(); i++) {
            float place = 2 * turn + Mth.TWO_PI * i / forge.souls();
            pose.pushPose();
            pose.translate(0.5 + far * Mth.sin(place), SOULS, 0.5 + far * Mth.cos(place));
            SoulLight.layer(pose, buffers, i >= forge.souls(), 0, BRIGHTER, BRIGHTER);
            pose.popPose();
        }
    }

    /** The two brains, turned so many degrees. */
    void brains(float turn, PoseStack pose, MultiBufferSource buffers, int light) {
        for (int half = 0; half < 2; half++) {
            pose.pushPose();
            pose.translate(0.5, 0.25, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 * half - turn));
            pose.translate(0, 0, 0.1);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            brain.draw(pose, buffers, light);
            pose.popPose();
        }
    }
}
