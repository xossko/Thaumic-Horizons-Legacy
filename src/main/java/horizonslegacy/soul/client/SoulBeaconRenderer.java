package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.soul.SoulBeaconBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The soul beacon's beam, as high as a beacon's, under the open sky (Thaumic Horizons' TileSoulBeaconRender). */
class SoulBeaconRenderer implements BlockEntityRenderer<SoulBeaconBlockEntity> {
    private static final int HEIGHT = 256;
    private static final float[] WHITE = {1f, 1f, 1f};

    SoulBeaconRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SoulBeaconBlockEntity beacon, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = beacon.getLevel();
        if (level != null && level.canSeeSky(beacon.getBlockPos().above())) {
            int height = Mth.ceil(HEIGHT * beacon.height(level.getGameTime(), partialTick));
            BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1f, level.getGameTime(), 0, height, WHITE, 0.2f, 0.3f);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(SoulBeaconBlockEntity beacon) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return HEIGHT;
    }

    @Override
    public boolean shouldRender(SoulBeaconBlockEntity beacon, Vec3 camera) {
        return Vec3.atCenterOf(beacon.getBlockPos()).multiply(1, 0, 1).closerThan(camera.multiply(1, 0, 1), getViewDistance());
    }
}
