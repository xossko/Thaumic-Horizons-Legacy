package horizonslegacy.focus.client.mixin;

import horizonslegacy.vat.client.VatView;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What the eye is in: a vat's liquid is water, which narrows the view and tells a shader pack to draw its own water fog. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Inject(method = {"getFluidInCamera", "m_167685_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void horizonslegacy$vat(CallbackInfoReturnable<FogType> read) {
        if (VatView.inLiquid((Camera) (Object) this)) {
            read.setReturnValue(FogType.WATER);
        }
    }
}
