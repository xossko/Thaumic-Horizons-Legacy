package horizonslegacy.core;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.EffectService;

/**
 * Thaumic Legacy's effects under the terms Thaumic Horizons called Thaumcraft's with: colours as three parts from 0 to 1 and places
 * as blocks. On a server level they are sent to the players near by, on a client level shown at once.
 */
public final class Effects {
    private Effects() {
    }

    /** Thaumic Legacy's service: everything not wrapped here. */
    public static EffectService service() {
        return ThaumicLegacyApi.effects();
    }

    /** A colour of three parts from 0 to 1 as RGB. */
    public static int rgb(float red, float green, float blue) {
        return Mth.color(Mth.clamp(red, 0f, 1f), Mth.clamp(green, 0f, 1f), Mth.clamp(blue, 0f, 1f));
    }

    /** Sparkles over the faces of a block. */
    public static void blockSparkles(Level level, BlockPos pos, int colour, int count) {
        service().blockSparkles(level, pos, colour, count);
    }

    /** A burst of light, 1 the size of a node's. */
    public static void burst(Level level, Vec3 at, float size) {
        service().burst(level, at, size);
    }

    /** A thin arc of lightning that rises by the hump between its ends. */
    public static void arc(Level level, Vec3 from, Vec3 to, float red, float green, float blue, float hump) {
        service().arc(level, from, to, rgb(red, green, blue), hump);
    }

    /** A rune floating beside a block; a negative gravity lets it rise. */
    public static void rune(Level level, BlockPos pos, float red, float green, float blue, int duration, float gravity) {
        service().rune(level, Vec3.atCenterOf(pos), rgb(red, green, blue), duration, gravity);
    }

    /** A bolt as between two aura nodes. */
    public static void nodeBolt(Level level, Vec3 from, Vec3 to) {
        service().nodeBolt(level, from, to);
    }

    /** One wisp of light hanging in the air, drawn where a random spread of it falls. */
    public static void wispNear(Level level, Vec3 centre, double spread, float size, int colour) {
        Vec3 at = centre.add((level.random.nextFloat() - level.random.nextFloat()) * spread, (level.random.nextFloat() - level.random.nextFloat()) * spread,
                (level.random.nextFloat() - level.random.nextFloat()) * spread);
        service().wisp(level, at, Vec3.ZERO, colour, size, 0f);
    }
}
