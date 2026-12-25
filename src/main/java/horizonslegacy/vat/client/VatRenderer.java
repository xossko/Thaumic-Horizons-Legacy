package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.VatBlockEntity;
import horizonslegacy.vat.VatGrowth;
import horizonslegacy.vat.VatMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * What floats in a vat: a creature, a body without a soul, or the sample it is to grow from (Thaumic Horizons' TileVatSlaveRender). The
 * liquid and the glass before it follow: {@link VatWalls}.
 */
final class VatRenderer implements BlockEntityRenderer<VatBlockEntity> {
    private static final ResourceLocation EFFIGY = HorizonsLegacy.id("textures/models/corpseeffigy.png");
    private static final ResourceLocation BODY = HorizonsLegacy.id("textures/models/corpseeffigyrevived.png");
    /** The neck of a body in the vat, over the lid's block. */
    private static final double NECK = -0.7;
    private static final double FEET = -1.75;
    private final EntityRenderDispatcher entities;
    private final ItemRenderer items;
    private final BodyModel body;

    VatRenderer(BlockEntityRendererProvider.Context context) {
        entities = context.getEntityRenderer();
        items = context.getItemRenderer();
        body = new BodyModel(context.getModelSet());
    }

    @Override
    public void render(VatBlockEntity vat, float partialTick, PoseStack pose, MultiBufferSource buffers, int lidLight, int overlay) {
        Minecraft game = Minecraft.getInstance();
        if (vat.getLevel() == null || game.player == null) {
            return;
        }
        contents(vat, partialTick, pose, buffers, game);
        if (buffers instanceof MultiBufferSource.BufferSource source) {
            // these wait for the end of the frame otherwise, and would cover the liquid
            source.endBatch(Sheets.cutoutBlockSheet());
            source.endBatch(Sheets.translucentItemSheet());
            source.endBatch(Sheets.translucentCullBlockSheet());
        }
        if (vat.getLevel() == game.level) {
            VatWalls.follow(vat.getBlockPos());
        }
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    private void contents(VatBlockEntity vat, float partialTick, PoseStack pose, MultiBufferSource buffers, Minecraft game) {
        // the lid lets no light into its own block
        int light = LevelRenderer.getLightColor(vat.getLevel(), vat.getBlockPos().below());
        double bob = 0.1 * Mth.cos((game.player.tickCount + partialTick) * Mth.DEG_TO_RAD);
        LivingEntity creature = vat.creature();
        if (creature != null) {
            if (vat.mode() == VatMode.GROWING) {
                float grown = Mth.clamp((VatGrowth.GROWTH - vat.progress() + partialTick) / VatGrowth.GROWTH, 0, 1);
                creature(creature, 0, partialTick, pose, grown >= 1 ? buffers : new FadingBuffers(buffers, grown), light);
            } else {
                creature(creature, bob, partialTick, pose, buffers, light);
            }
        } else if (vat.mode() == VatMode.EFFIGY) {
            body(EFFIGY, bob, pose, buffers, light);
        } else if (vat.mode() == VatMode.BODY || vat.mode() == VatMode.INFUSING) {
            body(BODY, bob, pose, buffers, light);
        } else {
            sample(vat, vat.items().getStackInSlot(VatBlockEntity.SAMPLE), bob, pose, buffers, light);
        }
    }

    private void creature(LivingEntity creature, double bob, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // no shadow falls in the liquid
        entities.setRenderShadow(false);
        try {
            entities.render(creature, 0.5, FEET + bob, 0.5, creature.getYRot(), partialTick, pose, buffers, light);
        } finally {
            entities.setRenderShadow(true);
        }
    }

    private void body(ResourceLocation skin, double bob, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.5, NECK - bob, 0.5);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light);
        pose.popPose();
    }

    private void sample(VatBlockEntity vat, ItemStack stack, double bob, PoseStack pose, MultiBufferSource buffers, int light) {
        if (stack.isEmpty()) {
            return;
        }
        float size = items.getModel(stack, vat.getLevel(), null, 0).getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y();
        pose.pushPose();
        pose.translate(0.5, -0.9 + bob + 0.25 * size, 0.5);
        items.renderStatic(stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, vat.getLevel(), 0);
        pose.popPose();
    }
}
