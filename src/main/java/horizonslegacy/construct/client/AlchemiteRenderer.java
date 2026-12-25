package horizonslegacy.construct.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.construct.PrimedAlchemite;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Lit alchemite: its block, flashing white and swelling just before it goes off, as vanilla's TNT. */
final class AlchemiteRenderer extends EntityRenderer<PrimedAlchemite> {
    private static final float SWELLS_FOR = 10f;

    private final BlockRenderDispatcher blocks;

    AlchemiteRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5f;
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(PrimedAlchemite lit, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int fuse = lit.getFuse();
        float swelling = 1f - Mth.clamp((fuse - partial + 1f) / SWELLS_FOR, 0f, 1f);
        float size = 1f + 0.3f * swelling * swelling * swelling * swelling;
        pose.pushPose();
        pose.translate(0f, 0.5f, 0f);
        pose.scale(size, size, size);
        pose.mulPose(Axis.YP.rotationDegrees(-90f));
        pose.translate(-0.5f, -0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(90f));
        TntMinecartRenderer.renderWhiteSolidBlock(blocks, ConstructContent.ALCHEMITE.get().defaultBlockState(), pose, buffers, light, fuse / 5 % 2 == 0);
        pose.popPose();
        super.render(lit, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PrimedAlchemite lit) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
