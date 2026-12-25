package horizonslegacy.focus.client.mixin;

import horizonslegacy.focus.client.EvanescentView;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a chunk section reads while it is drawn anew: the blocks an evanescent lens looks through are faint panes there. */
@Mixin(RenderChunkRegion.class)
public abstract class RenderChunkRegionMixin implements BlockAndTintGetter {
    @Inject(method = {"getBlockState", "m_8055_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void horizonslegacy$evanescent(BlockPos pos, CallbackInfoReturnable<BlockState> read) {
        EvanescentView.Shown shown = EvanescentView.at(pos);
        if (shown != null) {
            read.setReturnValue(shown.state());
        }
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        EvanescentView.Shown shown = EvanescentView.at(pos);
        return shown == null ? getLightEngine().getLayerListener(layer).getLightValue(pos) : shown.light(layer);
    }
}
