package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.core.client.Billboard;
import horizonslegacy.core.client.Retextured;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Pig;

/** A pig that pulses from within, with the light of a pure node round it. */
public class TaintfeederRenderer extends PigRenderer {
    private static final ResourceLocation TEXTURE = Retextured.texture("taintfeeder");
    /** The layer of the nodes' sheet and its colour. */
    private static final int AURA_ROW = 6;
    private static final int AURA_COLOUR = 0xAADDFF;

    public TaintfeederRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new Pulse(this, new PigModel<>(context.bakeLayer(ModelLayers.PIG_SADDLE))));
    }

    @Override
    public ResourceLocation getTextureLocation(Pig pig) {
        return TEXTURE;
    }

    @Override
    public void render(Pig pig, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(pig, yaw, partialTick, pose, buffers, light);
        if (!pig.isInvisible()) {
            pose.pushPose();
            pose.translate(0, pig.getBbHeight() / 1.75, 0);
            Billboard.node(pose, buffers, AURA_ROW, pig.tickCount, 2f, AURA_COLOUR, 1f);
            pose.popPose();
        }
    }

    private static final class Pulse extends RenderLayer<Pig, PigModel<Pig>> {
        private static final ResourceLocation GLOW = Retextured.texture("taintfeeder_eyes");
        private static final float TIME = 45;
        private static final float STRENGTH = 0.32f;

        /** A little larger than the pig. */
        private final PigModel<Pig> shell;

        private Pulse(RenderLayerParent<Pig, PigModel<Pig>> parent, PigModel<Pig> shell) {
            super(parent);
            this.shell = shell;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Pig pig, float walk, float walkSpeed, float partialTick, float age,
                float headYaw, float headPitch) {
            if (!pig.isInvisible()) {
                float alpha = STRENGTH + STRENGTH * Mth.sin((pig.tickCount + partialTick) / TIME * Mth.TWO_PI);
                getParentModel().copyPropertiesTo(shell);
                shell.prepareMobModel(pig, walk, walkSpeed, partialTick);
                shell.setupAnim(pig, walk, walkSpeed, age, headYaw, headPitch);
                shell.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(GLOW)), LightTexture.FULL_BRIGHT,
                        LivingEntityRenderer.getOverlayCoords(pig, 0f), 1f, 1f, 1f, alpha);
            }
        }
    }
}
