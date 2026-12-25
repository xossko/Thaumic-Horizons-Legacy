package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.soul.LostSoul;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** A lost soul: a light and nothing else (Thaumic Horizons' RenderSoul). */
class LostSoulRenderer extends EntityRenderer<LostSoul> {
    LostSoulRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public void render(LostSoul soul, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (soul.isAlive()) {
            pose.pushPose();
            pose.translate(0, soul.getBbHeight() / 2, 0);
            SoulLight.free(pose, buffers, soul.tickCount);
            pose.popPose();
        }
        super.render(soul, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LostSoul soul) {
        return SoulLight.TEXTURE;
    }
}
