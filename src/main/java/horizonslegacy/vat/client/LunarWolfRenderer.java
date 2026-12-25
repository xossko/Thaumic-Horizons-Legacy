package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.core.client.Billboard;
import horizonslegacy.core.client.Retextured;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;

/** A wolf in the light of the moon, which waxes and wanes with it. */
public class LunarWolfRenderer extends WolfRenderer {
    private static final ResourceLocation TEXTURE = Retextured.texture("lunarwolf");
    private static final int AURA_ROW = 1;
    private static final int AURA_COLOUR = 0xAADDFF;
    private static final long NIGHTFALL = 12000;

    public LunarWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Wolf wolf) {
        return TEXTURE;
    }

    @Override
    public void render(Wolf wolf, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(wolf, yaw, partialTick, pose, buffers, light);
        float moon = wolf.level().getMoonBrightness();
        if (moon > 0 && !wolf.isInvisible() && wolf.level().getDayTime() % Level.TICKS_PER_DAY >= NIGHTFALL) {
            pose.pushPose();
            pose.translate(0, wolf.getBbHeight() / 1.75, 0);
            Billboard.node(pose, buffers, AURA_ROW, wolf.tickCount, 3 * moon, AURA_COLOUR, 0.75f);
            pose.popPose();
        }
    }
}
