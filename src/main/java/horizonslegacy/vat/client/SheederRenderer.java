package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.core.client.Retextured;
import horizonslegacy.vat.Sheeder;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** The sheeder: a spider's body under a coat of silk that comes off with the shears. */
public class SheederRenderer extends MobRenderer<Sheeder, SpiderModel<Sheeder>> {
    private static final ResourceLocation TEXTURE = Retextured.texture("sheeder");
    private static final ResourceLocation SILK = Retextured.texture("sheederoverlay");

    public SheederRenderer(EntityRendererProvider.Context context) {
        super(context, new Grazer(context.bakeLayer(ModelLayers.SPIDER)), 0.8f);
        addLayer(new Silk(this, new Grazer(context.bakeLayer(ModelLayers.SPIDER))));
    }

    @Override
    public ResourceLocation getTextureLocation(Sheeder sheeder) {
        return TEXTURE;
    }

    /** It dies on its back. */
    @Override
    protected float getFlipDegrees(Sheeder sheeder) {
        return 180f;
    }

    /** A spider that lowers its head to the grass. */
    private static final class Grazer extends SpiderModel<Sheeder> {
        private final ModelPart head;
        private float grazing;

        private Grazer(ModelPart root) {
            super(root);
            head = root.getChild("head");
        }

        @Override
        public void prepareMobModel(Sheeder sheeder, float walk, float walkSpeed, float partialTick) {
            grazing = sheeder.grazing(partialTick);
        }

        @Override
        public void setupAnim(Sheeder sheeder, float walk, float walkSpeed, float age, float headYaw, float headPitch) {
            super.setupAnim(sheeder, walk, walkSpeed, age, headYaw, headPitch);
            head.xRot += grazing * 0.6f;
        }
    }

    private static final class Silk extends RenderLayer<Sheeder, SpiderModel<Sheeder>> {
        private final SpiderModel<Sheeder> model;

        private Silk(RenderLayerParent<Sheeder, SpiderModel<Sheeder>> parent, SpiderModel<Sheeder> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Sheeder sheeder, float walk, float walkSpeed, float partialTick, float age,
                float headYaw, float headPitch) {
            if (!sheeder.isSheared()) {
                coloredCutoutModelCopyLayerRender(getParentModel(), model, SILK, pose, buffers, light, sheeder, walk, walkSpeed, age, headYaw, headPitch,
                        partialTick, 1f, 1f, 1f);
            }
        }
    }
}
