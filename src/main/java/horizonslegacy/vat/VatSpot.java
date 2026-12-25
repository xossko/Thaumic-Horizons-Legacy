package horizonslegacy.vat;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Where a block of a formed vat stands in its layer, seen from the vat's axis. */
public enum VatSpot implements StringRepresentable {
    CENTER(0, 0), NORTH(0, -1), NORTH_EAST(1, -1), EAST(1, 0), SOUTH_EAST(1, 1), SOUTH(0, 1), SOUTH_WEST(-1, 1), WEST(-1, 0), NORTH_WEST(-1, -1);

    /** Blocks from the axis to this spot. */
    public final int x;
    public final int z;

    VatSpot(int x, int z) {
        this.x = x;
        this.z = z;
    }

    public boolean corner() {
        return x != 0 && z != 0;
    }

    /** A spot at the middle of a side: at the bottom these take essentia in. */
    public boolean side() {
        return (x == 0) != (z == 0);
    }

    public static VatSpot at(int x, int z) {
        for (VatSpot spot : values()) {
            if (spot.x == x && spot.z == z) {
                return spot;
            }
        }
        throw new IllegalArgumentException("No spot " + x + ", " + z + " in a vat");
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
