package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.soul.InspiratronBlockEntity;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The brain in the inspiratron's brine: it bobs and follows a player with its gaze (Thaumic Horizons' TileInspiratronRender). */
class InspiratronRenderer implements BlockEntityRenderer<InspiratronBlockEntity> {
    static final ModelLayerLocation BRINE = new ModelLayerLocation(HorizonsLegacy.id("inspiratron"), "brine");
    private static final ResourceLocation BRINE_TEXTURE = HorizonsLegacy.id("textures/models/jarbrine.png");

    private final BrainModel brain;
    private final ModelPart brine;

    InspiratronRenderer(EntityModelSet models) {
        brain = new BrainModel(models.bakeLayer(BrainModel.LAYER));
        brine = models.bakeLayer(BRINE);
    }

    static LayerDefinition createBrine() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("brine", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -13, -4, 8, 11, 8), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(InspiratronBlockEntity inspiratron, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = inspiratron.getLevel() == null ? 0 : inspiratron.getLevel().getGameTime() % 24000 + partialTick;
        brain(-Mth.sin(time / 14) * 0.03f, inspiratron.gaze(partialTick), pose, buffers, light);
    }

    /** The brain so much higher than it rests, looking that way, and the brine about it. */
    void brain(float higher, float gaze, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.5, 0.445 + higher, 0.5);
        pose.mulPose(Axis.YP.rotation(gaze));
        brain.draw(pose, buffers, light);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        brine.render(pose, buffers.getBuffer(RenderType.entityTranslucent(BRINE_TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
