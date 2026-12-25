package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.client.Retextured;
import net.minecraft.client.model.CatModel;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cat;

/** A black cat in a witch's hat. */
public class FamiliarRenderer extends CatRenderer {
    public static final ModelLayerLocation HAT = new ModelLayerLocation(HorizonsLegacy.id("familiar"), "hat");
    private static final ResourceLocation TEXTURE = Retextured.texture("familiar");

    public FamiliarRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new Hat(this, new CatModel<>(context.bakeLayer(HAT))));
    }

    @Override
    public ResourceLocation getTextureLocation(Cat cat) {
        return TEXTURE;
    }

    /** A cat of which only the hat on its head is there, so that it nods and grows with the cat under it. */
    public static LayerDefinition createHat() {
        MeshDefinition mesh = OcelotModel.createBodyMesh(CubeDeformation.NONE);
        PartDefinition root = mesh.getRoot();
        for (String part : new String[] {"body", "tail1", "tail2", "left_hind_leg", "right_hind_leg", "left_front_leg", "right_front_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(16, 24).addBox(-3f, -3f, -3.5f, 6f, 1f, 6f)
                .texOffs(48, 0).addBox(-1.5f, -5f, -2f, 3f, 2f, 3f)
                .texOffs(48, 8).addBox(-1f, -6f, -1.5f, 2f, 1f, 2f)
                .texOffs(48, 11).addBox(-0.5f, -7f, -1f, 1f, 1f, 1f)
                .texOffs(48, 13).addBox(-1f, -4f, -3f, 2f, 1f, 1f), PartPose.offset(0f, 15f, -9f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static final class Hat extends RenderLayer<Cat, CatModel<Cat>> {
        private final CatModel<Cat> model;

        private Hat(RenderLayerParent<Cat, CatModel<Cat>> parent, CatModel<Cat> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Cat cat, float walk, float walkSpeed, float partialTick, float age,
                float headYaw, float headPitch) {
            coloredCutoutModelCopyLayerRender(getParentModel(), model, TEXTURE, pose, buffers, light, cat, walk, walkSpeed, age, headYaw, headPitch, partialTick,
                    1f, 1f, 1f);
        }
    }
}
