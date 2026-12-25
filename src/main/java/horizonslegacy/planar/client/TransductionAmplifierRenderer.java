package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.core.FacingMachineBlock;
import horizonslegacy.planar.TransductionAmplifierBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The amplifier with its four pistons, which slide out and light up while it works (Thaumic Horizons' TileTransductionAmplifierRender). */
final class TransductionAmplifierRenderer implements BlockEntityRenderer<TransductionAmplifierBlockEntity> {
    /** Ticks at work for a block of the pistons' way. */
    private static final float SLOWNESS = 137;
    private static final int GLOW = 0xCCCC00;

    @Override
    public void render(TransductionAmplifierBlockEntity amplifier, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = amplifier.getBlockState().getValue(FacingMachineBlock.FACING);
        float moving = amplifier.active() ? partial : amplifier.count() > 0 ? -partial : 0;
        float out = Mth.clamp(amplifier.count() + moving, 0, TransductionAmplifierBlockEntity.STROKE) / SLOWNESS;
        float time = amplifier.getLevel().getGameTime() % 24000 + partial;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (facing.getAxis() == Direction.Axis.Y) {
            pose.mulPose(Axis.XP.rotationDegrees(facing == Direction.UP ? 90 : -90));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        }
        pose.translate(0, 0, -0.5);
        part(pose, buffers, PartModels.AMPLIFIER_LOCK, PartModels.AMPLIFIER_LOCK_GLOW, glow(out, time), light, overlay);
        for (int piston = 0; piston < 4; piston++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(90 * piston));
            pose.mulPose(Axis.YP.rotationDegrees(45));
            pose.translate(0, 0, out);
            part(pose, buffers, PartModels.AMPLIFIER_PISTON, PartModels.AMPLIFIER_PISTON_GLOW, glow(out, time + piston * 5), light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Draws a part, whose own middle is the pose's origin, and its light over it. */
    private static void part(PoseStack pose, MultiBufferSource buffers, ResourceLocation body, ResourceLocation glow, int shine, int light, int overlay) {
        pose.translate(-0.5, -0.5, 0);
        PartModels.solid(pose, buffers, body, 0xFFFFFF, light, overlay);
        PartModels.clear(pose, buffers, glow, GLOW, shine, overlay);
        pose.translate(0.5, 0.5, 0);
    }

    /** The light of the glowing lines, stronger the farther the pistons are out, with a slow pulse. */
    private static int glow(float out, float time) {
        return Math.min(240, 50 + (int) (170 * out * 2.5f * (Mth.sin(time / 3) * 0.1f + 0.9f)));
    }
}
