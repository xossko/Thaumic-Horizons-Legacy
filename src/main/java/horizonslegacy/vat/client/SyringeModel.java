package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A syringe lying along x, its needle to -x, a block and a half over its origin (Thaumic Horizons' ModelSyringe). */
final class SyringeModel {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(HorizonsLegacy.id("syringe"), "main");
    private static final ResourceLocation TEXTURE = HorizonsLegacy.id("textures/models/syringe.png");
    private final ModelPart glass;
    private final ModelPart metal;

    SyringeModel(EntityModelSet models) {
        ModelPart root = models.bakeLayer(LAYER);
        glass = root.getChild("glass");
        metal = root.getChild("metal");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("glass", CubeListBuilder.create().texOffs(0, 0).addBox(-3, 21, -1, 9, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("metal", CubeListBuilder.create().texOffs(25, 0).addBox(-7, 22, 0, 4, 1, 1).texOffs(0, 8).addBox(6, 22, 0, 1, 1, 1)
                .texOffs(0, 12).addBox(7, 21, -1, 1, 3, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    void render(PoseStack pose, MultiBufferSource buffers, int light, int colour) {
        metal.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        glass.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY, (colour >> 16 & 255) / 255f,
                (colour >> 8 & 255) / 255f, (colour & 255) / 255f, 1f);
    }

    ResourceLocation texture() {
        return TEXTURE;
    }
}
