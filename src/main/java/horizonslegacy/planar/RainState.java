package horizonslegacy.planar;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.HorizonsNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Whether it rains in the overworld, for a client that is elsewhere: every planar cloud rains with the overworld (Thaumic Horizons'
 * PacketRainState).
 */
public record RainState(boolean raining) {
    /** What this client was told last. */
    private static boolean shown;

    void write(FriendlyByteBuf to) {
        to.writeBoolean(raining);
    }

    static RainState read(FriendlyByteBuf from) {
        return new RainState(from.readBoolean());
    }

    void receive() {
        shown = raining;
    }

    /** Whether the clouds rain on this client. */
    public static boolean shown() {
        return shown;
    }

    /** The client has left its world. */
    public static void forget() {
        shown = false;
    }

    /** Tells the players when it changes. */
    @Mod.EventBusSubscriber(modid = HorizonsLegacy.MODID)
    static final class Watch {
        private static boolean told;

        private Watch() {
        }

        @SubscribeEvent
        static void tick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.getServer().overworld().isRaining() != told) {
                told = !told;
                HorizonsNetwork.toEveryone(new RainState(told));
            }
        }

        @SubscribeEvent
        static void login(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                HorizonsNetwork.toPlayer(player, new RainState(told));
            }
        }

        @SubscribeEvent
        static void stopped(ServerStoppedEvent event) {
            told = false;
        }
    }
}
