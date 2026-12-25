package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A brain kept in brine. */
final class BrainModel {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(HorizonsLegacy.id("brain"), "main");
    /** Its size in the machines, and how tall it is there without the stem. */
    private static final float SCALE = 0.4f;
    static final float HEIGHT = 10 * SCALE / 16;
    private static final ResourceLocation TEXTURE = HorizonsLegacy.id("textures/models/brain.png");

    private final ModelPart brain;

    BrainModel(ModelPart brain) {
        this.brain = brain;
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("lobes", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -10, -8, 12, 10, 16), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("cerebellum", CubeListBuilder.create().texOffs(64, 0).addBox(-4, -1, 0.5f, 8, 4, 7), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("stem", CubeListBuilder.create().texOffs(0, 32).addBox(-1, -1, -1, 2, 6, 2),
                PartPose.offsetAndRotation(0, 1, -0.5f, 0.4f, 0, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Draws it standing on the pose's origin, its face to the south. */
    void draw(PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        brain.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
