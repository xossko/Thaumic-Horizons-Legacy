package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.core.client.Retextured;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HorseArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Horse;

/** A horse with a skin of its own, parts of which glow, that wears any horse armour over it. */
public class SteedRenderer extends AbstractHorseRenderer<Horse, HorseModel<Horse>> {
    private static final float SIZE = 1.1f;
    private final ResourceLocation skin;

    public SteedRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new HorseModel<>(context.bakeLayer(ModelLayers.HORSE)), SIZE);
        skin = Retextured.texture("horse/" + name);
        addLayer(new Glow(this, Retextured.texture("horse/" + name + "_glow")));
        addLayer(new HorseArmorLayer(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(Horse horse) {
        return skin;
    }

    /** The bright parts of the skin once more, in full light. */
    private static final class Glow extends RenderLayer<Horse, HorseModel<Horse>> {
        private final ResourceLocation picture;

        private Glow(RenderLayerParent<Horse, HorseModel<Horse>> parent, ResourceLocation picture) {
            super(parent);
            this.picture = picture;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float walk, float walkSpeed, float partialTick, float age,
                float headYaw, float headPitch) {
            if (!horse.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(picture)), LightTexture.FULL_BRIGHT,
                        LivingEntityRenderer.getOverlayCoords(horse, 0f), 1f, 1f, 1f, 1f);
            }
        }
    }
}
