package horizonslegacy.focus.client.mixin;

import horizonslegacy.focus.client.EvanescentView;
import horizonslegacy.planar.client.PlaneLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same in Embeddium, whose sections read a copy of their own; without it nothing happens here. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.world.WorldSlice", remap = false)
public abstract class EmbeddiumSliceMixin {
    @Inject(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void horizonslegacy$evanescent(int x, int y, int z, CallbackInfoReturnable<BlockState> read) {
        EvanescentView.Shown shown = EvanescentView.at(x, y, z);
        if (shown != null) {
            read.setReturnValue(shown.state());
        }
    }

    @Inject(method = {"getBrightness", "m_45517_"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void horizonslegacy$light(LightLayer layer, BlockPos pos, CallbackInfoReturnable<Integer> read) {
        EvanescentView.Shown shown = EvanescentView.at(pos);
        if (shown != null) {
            read.setReturnValue(PlaneLight.floor(layer, shown.light(layer)));
        }
    }

    @Inject(method = {"getBrightness", "m_45517_"}, at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void horizonslegacy$plane(LightLayer layer, BlockPos pos, CallbackInfoReturnable<Integer> read) {
        int lit = PlaneLight.floor(layer, read.getReturnValue());
        if (lit != read.getReturnValue()) {
            read.setReturnValue(lit);
        }
    }
}
