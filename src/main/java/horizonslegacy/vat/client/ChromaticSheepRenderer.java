package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.vat.ChromaticSheep;
import net.minecraft.client.model.SheepFurModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** A sheep whose fleece runs from one colour into the next. */
public class ChromaticSheepRenderer extends MobRenderer<ChromaticSheep, SheepModel<ChromaticSheep>> {
    private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/sheep/sheep.png");

    public ChromaticSheepRenderer(EntityRendererProvider.Context context) {
        super(context, new SheepModel<>(context.bakeLayer(ModelLayers.SHEEP)), 0.7f);
        addLayer(new Fleece(this, new SheepFurModel<>(context.bakeLayer(ModelLayers.SHEEP_FUR))));
    }

    @Override
    public ResourceLocation getTextureLocation(ChromaticSheep sheep) {
        return SKIN;
    }

    private static final class Fleece extends RenderLayer<ChromaticSheep, SheepModel<ChromaticSheep>> {
        private static final ResourceLocation WOOL = new ResourceLocation("textures/entity/sheep/sheep_fur.png");
        private final SheepFurModel<ChromaticSheep> model;

        private Fleece(RenderLayerParent<ChromaticSheep, SheepModel<ChromaticSheep>> parent, SheepFurModel<ChromaticSheep> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChromaticSheep sheep, float walk, float walkSpeed, float partialTick, float age,
                float headYaw, float headPitch) {
            if (!sheep.isSheared()) {
                float[] colour = sheep.shownColour(partialTick);
                coloredCutoutModelCopyLayerRender(getParentModel(), model, WOOL, pose, buffers, light, sheep, walk, walkSpeed, age, headYaw, headPitch, partialTick,
                        colour[0], colour[1], colour[2]);
            }
        }
    }
}
