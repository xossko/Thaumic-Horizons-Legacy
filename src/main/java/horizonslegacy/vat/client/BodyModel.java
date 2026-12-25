package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** A body that no soul is in: a figure with a child's large head. Its origin is the neck, and it hangs down along +y, in blocks. */
final class BodyModel {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(HorizonsLegacy.id("corpse_effigy"), "main");
    private static final float HEAD = 1.2f;
    private static final float TRUNK = 0.8f;
    private static final float ARMS_OUT = 0.1f;
    private final ModelPart head;
    private final ModelPart[] trunk;

    BodyModel(EntityModelSet models) {
        ModelPart root = models.bakeLayer(LAYER);
        head = root.getChild("head");
        ModelPart right = root.getChild("right_arm");
        ModelPart left = root.getChild("left_arm");
        right.zRot = ARMS_OUT;
        left.zRot = -ARMS_OUT;
        trunk = new ModelPart[] {root.getChild("body"), right, left, root.getChild("right_leg"), root.getChild("left_leg")};
    }

    static LayerDefinition layer() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 32);
    }

    void render(PoseStack pose, VertexConsumer to, int light) {
        pose.pushPose();
        pose.scale(HEAD, HEAD, HEAD);
        head.render(pose, to, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        pose.pushPose();
        pose.scale(TRUNK, TRUNK, TRUNK);
        for (ModelPart part : trunk) {
            part.render(pose, to, light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }
}
