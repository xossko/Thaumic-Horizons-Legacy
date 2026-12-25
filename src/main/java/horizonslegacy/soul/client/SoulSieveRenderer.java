package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.core.client.PartModel;
import horizonslegacy.soul.SoulSieveBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/** The grid that goes up and down in the sieve, the sand below it and the souls that leave it (Thaumic Horizons' TileSoulSieveRender). */
class SoulSieveRenderer implements BlockEntityRenderer<SoulSieveBlockEntity> {
    static final PartModel GRID = PartModel.of("soul_sieve_grid");
    static final PartModel SAND = PartModel.of("soul_sieve_sand");

    /** Ticks a soul is on its way up, and the ticks between two of them; so many more come one after another at the end of a shake. */
    private static final int RISE = 48;
    private static final int BETWEEN = 6;
    private static final int PUFF = 10;
    private static final int BETWEEN_PUFFED = 3;
    /** Where they leave the sand, where the brain above takes them in, and how far from the middle they start. */
    private static final double SAND_TOP = 0.95;
    private static final double BRAIN = 1.6;
    private static final double FAR = 0.28;
    /** The turn from one to the next, which never brings two to the same side. */
    private static final float APART = 2.4f;

    SoulSieveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SoulSieveBlockEntity sieve, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0, -sieve.gridDepth(partialTick), 0);
        GRID.draw(sieve, pose, buffers, overlay);
        pose.popPose();
        if (sieve.left() > 0) {
            SAND.draw(sieve, pose, buffers, overlay);
        }
        if (sieve.working()) {
            souls(sieve.shaking(partialTick), false, pose, buffers);
            souls(sieve.shaking(partialTick), true, pose, buffers);
        }
    }

    private static void souls(float time, boolean glow, PoseStack pose, MultiBufferSource buffers) {
        for (int soul = 0; soul < SoulSieveBlockEntity.SHAKE / BETWEEN; soul++) {
            rise(time - soul * BETWEEN, soul, glow, pose, buffers);
        }
        for (int soul = 0; soul < PUFF; soul++) {
            rise(time - soul * BETWEEN_PUFFED, soul + 0.5f, glow, pose, buffers);
        }
    }

    /** A soul that has left the sand so many ticks ago, or will do so: it circles up into the brain of the machine above. */
    private static void rise(float ticks, float side, boolean glow, PoseStack pose, MultiBufferSource buffers) {
        float way = Mth.positiveModulo(ticks, SoulSieveBlockEntity.SHAKE) / RISE;
        if (way >= 1) {
            return;
        }
        float turn = APART * side + Mth.PI * way;
        double far = FAR * (1 - way * way);
        pose.pushPose();
        pose.translate(0.5 + far * Mth.sin(turn), Mth.lerp(way, SAND_TOP, BRAIN), 0.5 + far * Mth.cos(turn));
        SoulLight.layer(pose, buffers, glow, (int) (5 * side), 0.7f, Math.min(1f, Math.min(5 * way, 4 * (1 - way))));
        pose.popPose();
    }
}
