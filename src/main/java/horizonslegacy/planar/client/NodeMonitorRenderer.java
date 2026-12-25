package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.core.FacingMachineBlock;
import horizonslegacy.planar.NodeMonitorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

/** The monitor's glass, slowly turning, red and still when its node runs low (Thaumic Horizons' TileNodeMonitorRender). */
final class NodeMonitorRenderer implements BlockEntityRenderer<NodeMonitorBlockEntity> {
    /** How far from the block's middle it hangs, on the node's side. */
    private static final float OFF = 0.32f;

    @Override
    public void render(NodeMonitorBlockEntity monitor, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(monitor.getBlockState().getValue(FacingMachineBlock.FACING).getRotation());
        pose.mulPose(Axis.YP.rotationDegrees(monitor.turned(partial) % 360));
        pose.translate(-0.5, -0.5 - OFF, -0.5);
        PartModels.solid(pose, buffers, PartModels.MONITOR_FRAME, 0xFFFFFF, light, overlay);
        PartModels.clear(pose, buffers, monitor.warning() ? PartModels.MONITOR_SCREEN_ACTIVE : PartModels.MONITOR_SCREEN, 0xFFFFFF, light, overlay);
        pose.popPose();
    }
}
