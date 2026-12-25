package horizonslegacy.planar.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** The dark between the worlds: neither sun nor clouds, and everything far away fades into deep blue (Thaumic Horizons' WorldProviderPocketPlane). */
final class PlaneSky extends DimensionSpecialEffects {
    private static final Vec3 DARK = new Vec3(0.02734375, 0.01171875, 0.16015625);

    PlaneSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        return DARK;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
