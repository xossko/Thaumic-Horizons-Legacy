package horizonslegacy.focus.client.mixin;

import horizonslegacy.planar.client.PlaneLight;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The light that blocks, block entities and particles are drawn by. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = {"getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            "m_109537_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private static void horizonslegacy$plane(BlockAndTintGetter level, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> read) {
        int lit = PlaneLight.floor(read.getReturnValue());
        // the shading of corners counts on the dark inside a solid block
        if (lit != read.getReturnValue() && !state.isSolidRender(level, pos)) {
            read.setReturnValue(lit);
        }
    }
}
