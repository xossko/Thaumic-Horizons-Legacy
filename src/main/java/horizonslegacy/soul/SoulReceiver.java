package horizonslegacy.soul;

import net.minecraft.server.level.ServerLevel;

/** A block entity that takes the souls of the sieve below it (Thaumic Horizons' ISoulReceiver). */
public interface SoulReceiver {
    /** Whether it has a use for souls now. A sieve with nobody to take them rests. */
    boolean takesSouls();

    /** Takes that many scraps of souls. Only when {@link #takesSouls()} says so. */
    void takeSouls(ServerLevel level, int scraps);
}
