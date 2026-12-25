package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.animal.Cat;

/** A cat twice as large, in the coat it says it has. */
public class PantherRenderer extends CatRenderer {
    private static final float SIZE = 2;

    public PantherRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8f;
    }

    @Override
    protected void scale(Cat cat, PoseStack pose, float partialTick) {
        super.scale(cat, pose, partialTick);
        pose.scale(SIZE, SIZE, SIZE);
    }
}
