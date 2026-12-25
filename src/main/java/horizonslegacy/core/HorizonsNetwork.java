package horizonslegacy.core;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.planar.PlanarContent;
import horizonslegacy.soul.SoulContent;
import horizonslegacy.vat.VatContent;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The mod's channel. Each area registers its own messages in its {@code packets(Registrar)}; an area has 32 numbers of its own,
 * given in the order of its calls. A handler runs on the game's thread of the receiving side.
 */
public final class HorizonsNetwork {
    private static final String VERSION = "1";
    private static final int PER_AREA = 32;
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(HorizonsLegacy.id("main"), () -> VERSION, VERSION::equals,
            VERSION::equals);

    private HorizonsNetwork() {
    }

    public static void register() {
        area(0, packets -> packets.toClient(SyncOptions.class, SyncOptions::write, SyncOptions::read, SyncOptions::receive));
        area(1, VatContent::packets);
        area(2, SoulContent::packets);
        area(3, FocusContent::packets);
        area(4, PlanarContent::packets);
        area(5, ConstructContent::packets);
    }

    private static void area(int number, Consumer<Registrar> messages) {
        messages.accept(new Registrar(number * PER_AREA));
    }

    /** Registers one area's messages. */
    public static final class Registrar {
        private final int first;
        private int next;

        private Registrar(int first) {
            this.first = first;
            this.next = first;
        }

        /**
         * A message the server sends. The handler is called on the client's thread: name client classes only inside a class of the
         * area's client package that it calls.
         */
        public <T> void toClient(Class<T> type, BiConsumer<T, FriendlyByteBuf> write, Function<FriendlyByteBuf, T> read, Consumer<T> handle) {
            CHANNEL.messageBuilder(type, number(), NetworkDirection.PLAY_TO_CLIENT).encoder(write).decoder(read)
                    .consumerMainThread((message, context) -> handle.accept(message)).add();
        }

        /** A message a player's client sends; the handler gets that player and must check what the client claims. */
        public <T> void toServer(Class<T> type, BiConsumer<T, FriendlyByteBuf> write, Function<FriendlyByteBuf, T> read, BiConsumer<ServerPlayer, T> handle) {
            CHANNEL.messageBuilder(type, number(), NetworkDirection.PLAY_TO_SERVER).encoder(write).decoder(read)
                    .consumerMainThread((message, context) -> {
                        ServerPlayer sender = context.get().getSender();
                        if (sender != null) {
                            handle.accept(sender, message);
                        }
                    }).add();
        }

        private int number() {
            if (next - first >= PER_AREA) {
                throw new IllegalStateException("More than " + PER_AREA + " messages in one area");
            }
            return next++;
        }
    }

    // ---- sending ----

    /** From this client to the server. */
    public static void toServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    public static void toPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /** To every player who sees the entity, and to the entity itself when it is a player. */
    public static void toWatchers(Entity entity, Object message) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    /** To every player of the level within the distance of the place. */
    public static void near(ServerLevel level, Vec3 at, double distance, Object message) {
        CHANNEL.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(at.x, at.y, at.z, distance, level.dimension())), message);
    }

    public static void toEveryone(Object message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }
}
