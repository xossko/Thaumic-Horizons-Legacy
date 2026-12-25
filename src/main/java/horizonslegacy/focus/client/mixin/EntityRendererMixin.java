package horizonslegacy.focus.client.mixin;

import horizonslegacy.planar.client.PlaneLight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The light that creatures are drawn by, and what the player holds. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = {"getPackedLightCoords", "m_114505_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private void horizonslegacy$plane(Entity entity, float partialTick, CallbackInfoReturnable<Integer> read) {
        int lit = PlaneLight.floor(read.getReturnValue());
        if (lit != read.getReturnValue()) {
            read.setReturnValue(lit);
        }
    }
}
