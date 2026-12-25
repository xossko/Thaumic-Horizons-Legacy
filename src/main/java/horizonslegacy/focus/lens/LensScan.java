package horizonslegacy.focus.lens;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The end of a scan through the scholar's lens. The client counts how long its player looks; the server sees to the lens and the pace. */
public final class LensScan {
    /** How long one looks at a thing until it is scanned. */
    public static final int TICKS = 40;
    /** Less than the look takes, so that a delay on the way refuses no honest scan. */
    private static final int LEAST = TICKS * 3 / 4;
    private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();

    private LensScan() {
    }

    /** The client's word that its player has looked long enough. */
    public record Done() {
        public void write(FriendlyByteBuf out) {
        }

        public static Done read(FriendlyByteBuf in) {
            return new Done();
        }

        public void receive(ServerPlayer player) {
            complete(player);
        }
    }

    /** Scans what the player looks at, by the server's own view of it. */
    public static boolean complete(ServerPlayer player) {
        long now = player.serverLevel().getServer().getTickCount();
        Long last = LAST.get(player);
        if (!player.isAlive() || player.isSpectator() || WornLens.worn(player) != Lens.SCHOLARS || last != null && now - last < LEAST) {
            return false;
        }
        LAST.put(player, now);
        return ThaumicLegacyApi.scans().complete(player);
    }
}
