package horizonslegacy.core;

import horizonslegacy.HorizonsLegacy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** The server's options a client shows (research, tooltips), sent as a player joins and forgotten as they leave. */
public record SyncOptions(boolean pocketPlanes, boolean alternateGolemBell, int warpedTumorWarp) {
    @Nullable
    private static volatile SyncOptions received;

    static SyncOptions read(FriendlyByteBuf buffer) {
        return new SyncOptions(buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt());
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(pocketPlanes);
        buffer.writeBoolean(alternateGolemBell);
        buffer.writeVarInt(warpedTumorWarp);
    }

    /** What the server this client plays on has sent; null on a server and before joining one. */
    @Nullable
    static SyncOptions received() {
        return received;
    }

    static void receive(SyncOptions options) {
        received = options;
    }

    @Mod.EventBusSubscriber(modid = HorizonsLegacy.MODID)
    public static final class Joining {
        private Joining() {
        }

        @SubscribeEvent
        public static void joined(PlayerEvent.PlayerLoggedInEvent event) {
            // the host of a world opened to others reads the same file: only a player from outside needs them
            if (event.getEntity() instanceof ServerPlayer player && !player.server.isSingleplayerOwner(player.getGameProfile())) {
                HorizonsNetwork.toPlayer(player, new SyncOptions(HorizonsConfig.POCKET_PLANES.get(), HorizonsConfig.ALTERNATE_GOLEM_BELL.get(),
                        HorizonsConfig.WARPED_TUMOR_WARP.get()));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = HorizonsLegacy.MODID, value = Dist.CLIENT)
    public static final class Leaving {
        private Leaving() {
        }

        @SubscribeEvent
        public static void left(ClientPlayerNetworkEvent.LoggingOut event) {
            received = null;
        }
    }
}
