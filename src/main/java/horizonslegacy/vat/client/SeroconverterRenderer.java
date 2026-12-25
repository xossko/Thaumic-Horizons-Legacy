package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.vat.SeroconverterBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The syringe that hangs in a seroconverter with blood in it (Thaumic Horizons' TileBloodInfuserRender). */
final class SeroconverterRenderer implements BlockEntityRenderer<SeroconverterBlockEntity> {
    private static final int BLOOD = 0xFF0000;
    private final SyringeModel model;

    SeroconverterRenderer(BlockEntityRendererProvider.Context context) {
        model = new SyringeModel(context.getModelSet());
    }

    @Override
    public void render(SeroconverterBlockEntity seroconverter, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (seroconverter.hasBlood()) {
            pose.pushPose();
            pose.translate(1.90625, 0.75, 0.46875);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            model.render(pose, buffers, light, BLOOD);
            pose.popPose();
        }
    }
}
