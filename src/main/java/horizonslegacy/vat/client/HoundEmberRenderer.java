package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.core.client.Billboard;
import horizonslegacy.vat.HoundEmber;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumiclegacy.api.LegacyTextures;

/** A small flame that swells and pales as it burns out. */
public class HoundEmberRenderer extends EntityRenderer<HoundEmber> {
    /** The flame's pictures on the sheet of 16 by 16: the first one and how many follow it. */
    private static final int FIRST = 151;
    private static final int STEPS = 8;
    private static final int SHEET = 16;

    public HoundEmberRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HoundEmber ember, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = Math.min((ember.tickCount + partialTick) / HoundEmber.LIFE, 1f);
        int cell = FIRST + (int) (STEPS * age);
        float u = cell % SHEET / (float) SHEET;
        float v = cell / SHEET / (float) SHEET;
        Billboard.draw(pose, buffers, LegacyTextures.PARTICLES, u, v, u + 1f / SHEET, v + 1f / SHEET, 0.5f * (0.25f + age), 0xFFFFFF, 0.9f, true);
    }

    @Override
    public ResourceLocation getTextureLocation(HoundEmber ember) {
        return LegacyTextures.PARTICLES;
    }
}
