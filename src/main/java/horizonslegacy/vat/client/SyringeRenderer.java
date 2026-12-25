package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.vat.SyringeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A syringe in flight or stuck in something (Thaumic Horizons' RenderSyringe). */
final class SyringeRenderer extends EntityRenderer<SyringeEntity> {
    /** The middle of the model over its origin. */
    private static final double MIDDLE = 1.36;
    private final SyringeModel model;

    SyringeRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new SyringeModel(context.getModelSet());
    }

    @Override
    public void render(SyringeEntity syringe, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, syringe.yRotO, syringe.getYRot()) + 90));
        pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, syringe.xRotO, syringe.getXRot())));
        pose.translate(0, -MIDDLE, 0);
        model.render(pose, buffers, light, syringe.colour());
        pose.popPose();
        super.render(syringe, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SyringeEntity syringe) {
        return model.texture();
    }
}
