package horizonslegacy.planar.plane;

import horizonslegacy.planar.KeystoneReceptacleBlockEntity;
import horizonslegacy.planar.PlanarContent;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import org.jetbrains.annotations.Nullable;

/**
 * Journeys into the pocket planes and out of them. A journey asks for the land at its end and takes the player there once it is
 * loaded, so that no step into a vortex holds the server up; and never from inside a block's own tick, which would break the movement.
 */
public final class PlaneTravel {
    private static final TicketType<ChunkPos> AWAKE = TicketType.create("horizonslegacy_plane", Comparator.comparingLong(ChunkPos::toLong), 200);
    private static final int PATIENCE = 200;
    private static final double SWERVE = 8 * 8;

    /** Where a journey ends, worked out when the land there is loaded. */
    private record Arrival(Vec3 at, float yaw) {
    }

    private record Journey(ResourceKey<Level> from, Vec3 start, GlobalPos goal, Function<ServerLevel, Arrival> arrival, long latest) {
    }

    /** The block a player came out in: a way lies there. */
    private record Doorway(ResourceKey<Level> level, AABB box) {
    }

    private final PocketPlanes planes;
    private final Map<UUID, Journey> journeys = new HashMap<>();
    private final Map<UUID, Doorway> doorways = new HashMap<>();

    PlaneTravel(PocketPlanes planes) {
        this.planes = planes;
    }

    // ---- land ----

    /** Keeps the land round a place loaded for the next ten seconds. */
    static void awaken(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        level.getChunkSource().addRegionTicket(AWAKE, chunk, 3, chunk);
    }

    /** Whether the land round a place is loaded, a chunk more on every side. */
    static boolean ready(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (level.getChunkSource().getChunkNow(chunk.x + x, chunk.z + z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---- who may go ----

    /**
     * A player stands in a vortex or a curtain. True when the way is open to them now: on foot, and not just come through it (while
     * they stay in it after that, it stays shut: see {@link #keepShut}).
     */
    public static boolean mayGo(Entity entity) {
        if (!(entity instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isVehicle()) {
            return false;
        }
        if (player.isOnPortalCooldown()) {
            player.setPortalCooldown();
            return false;
        }
        return true;
    }

    // ---- the ways ----

    /** Through a vortex into its plane. */
    public void enter(ServerPlayer player, PocketPlane plane) {
        BlockPos vortex = plane.vortex();
        set(player, GlobalPos.of(PlanarContent.POCKET_PLANE, vortex), level -> new Arrival(Vec3.atBottomCenterOf(vortex), player.getYRot()));
    }

    /** Through the plane's own vortex back to the one it was opened from, or to where that was. */
    public void leave(ServerPlayer player, PocketPlane plane) {
        GlobalPos door = plane.door();
        if (outOfReach(player.server, door)) {
            sendHome(player);
            return;
        }
        set(player, door, level -> {
            Vec3 at = Vec3.atBottomCenterOf(door.pos());
            if (level.getBlockState(door.pos()).is(PlanarContent.PLANAR_VORTEX.get()) && SafePlace.room(level, at)) {
                return new Arrival(at, player.getYRot());
            }
            return new Arrival(standing(level, door.pos()), player.getYRot());
        });
    }

    /** Through a gateway outside into the plane its keystone names. */
    public void enter(ServerPlayer player, PocketPlane plane, int gate) {
        BlockPos foot = plane.gate(gate);
        set(player, GlobalPos.of(PlanarContent.POCKET_PLANE, foot),
                level -> new Arrival(Vec3.atBottomCenterOf(foot), PocketPlane.side(gate).getOpposite().toYRot()));
    }

    /** Through a plane's gateway to the receptacle that holds it open. */
    public void leave(ServerPlayer player, PocketPlane plane, int gate) {
        GlobalPos receptacle = plane.receptacle(gate);
        if (receptacle == null) {
            return;
        }
        if (player.server.getLevel(receptacle.dimension()) == null) {
            planes.closeGate(plane.id(), gate, receptacle);
            sendHome(player);
            return;
        }
        if (outOfReach(player.server, receptacle)) {
            sendHome(player);
            return;
        }
        set(player, receptacle, level -> {
            if (level.getBlockEntity(receptacle.pos()) instanceof KeystoneReceptacleBlockEntity frame && frame.holds(plane.id(), gate)) {
                return new Arrival(Vec3.atBottomCenterOf(receptacle.pos().below(3)), frame.axis() == Direction.Axis.X ? 0 : 270);
            }
            planes.closeGate(plane.id(), gate, receptacle);
            return new Arrival(standing(level, receptacle.pos().below(3)), player.getYRot());
        });
    }

    /** Whether a place lies in a dimension that is gone or beyond the world's border, which may have closed in since. */
    private static boolean outOfReach(MinecraftServer server, GlobalPos place) {
        ServerLevel level = server.getLevel(place.dimension());
        return level == null || !level.getWorldBorder().isWithinBounds(place.pos());
    }

    /** To the player's bed or the world's spawn. */
    public void sendHome(ServerPlayer player) {
        GlobalPos home = SafePlace.home(player);
        set(player, home, level -> new Arrival(standing(level, home.pos()), player.getYRot()));
    }

    /** Back to the middle of the plane. */
    void sendToMiddle(ServerPlayer player, PocketPlane plane) {
        enter(player, plane);
    }

    /** A place to stand near by; at worst on top of the land there. */
    private static Vec3 standing(ServerLevel level, BlockPos wanted) {
        Vec3 near = SafePlace.near(level, wanted);
        if (near != null) {
            return near;
        }
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wanted);
        if (top.getY() > level.getMinBuildHeight() && !level.dimensionType().hasCeiling()) {
            return Vec3.atBottomCenterOf(top);
        }
        // nothing to stand on: a step of the plane's own stone
        level.setBlockAndUpdate(wanted.below(), PlaneBlocks.FLOOR);
        level.destroyBlock(wanted, true);
        level.destroyBlock(wanted.above(), true);
        return Vec3.atBottomCenterOf(wanted);
    }

    private void set(ServerPlayer player, GlobalPos goal, Function<ServerLevel, Arrival> arrival) {
        if (!journeys.containsKey(player.getUUID())) {
            journeys.put(player.getUUID(), new Journey(player.level().dimension(), player.position(), goal, arrival, player.server.getTickCount() + PATIENCE));
        }
    }

    // ---- the going ----

    /**
     * The way stays shut to a player until they step out of the block they came out in. The way itself cannot see to that: the land there
     * may be loaded and not tick yet, and a player's portal cooldown is over in half a second.
     */
    private void keepShut(MinecraftServer server) {
        doorways.entrySet().removeIf(entry -> {
            ServerLevel level = server.getLevel(entry.getValue().level());
            if (level == null || !(level.getPlayerByUUID(entry.getKey()) instanceof ServerPlayer player) || !player.getBoundingBox().intersects(entry.getValue().box())) {
                return true;
            }
            player.setPortalCooldown();
            return false;
        });
    }

    /** A player stands where a journey or their last visit to this world ended, perhaps in a way. */
    void arrived(ServerPlayer player) {
        player.setPortalCooldown();
        doorways.put(player.getUUID(), new Doorway(player.level().dimension(), new AABB(player.blockPosition())));
    }

    void tick(MinecraftServer server) {
        keepShut(server);
        if (journeys.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<UUID, Journey>> all = Map.copyOf(journeys).entrySet().iterator(); all.hasNext();) {
            Map.Entry<UUID, Journey> entry = all.next();
            Journey journey = entry.getValue();
            ServerLevel from = server.getLevel(journey.from());
            ServerLevel to = server.getLevel(journey.goal().dimension());
            if (from == null || to == null || !(from.getPlayerByUUID(entry.getKey()) instanceof ServerPlayer player) || !player.isAlive() || player.isRemoved()
                    || player.isPassenger() || player.position().distanceToSqr(journey.start()) > SWERVE) {
                journeys.remove(entry.getKey());
                continue;
            }
            if (!ready(to, journey.goal().pos()) && server.getTickCount() < journey.latest()) {
                awaken(to, journey.goal().pos());
                continue;
            }
            journeys.remove(entry.getKey());
            to.getChunk(journey.goal().pos());
            move(player, to, journey.arrival().apply(to));
        }
    }

    /** Takes a player there in this tick. */
    private void move(ServerPlayer player, ServerLevel to, @Nullable Arrival arrival) {
        if (arrival == null) {
            return;
        }
        player.setPortalCooldown();
        if (player.serverLevel() == to) {
            player.teleportTo(to, arrival.at().x, arrival.at().y, arrival.at().z, arrival.yaw(), player.getXRot());
        } else {
            player.changeDimension(to, new ITeleporter() {
                @Override
                public PortalInfo getPortalInfo(Entity entity, ServerLevel level, Function<ServerLevel, PortalInfo> usual) {
                    return new PortalInfo(arrival.at(), Vec3.ZERO, arrival.yaw(), entity.getXRot());
                }

                @Override
                public boolean isVanilla() {
                    return false;
                }
            });
        }
        if (player.serverLevel() == to) {
            player.fallDistance = 0;
            arrived(player);
        }
    }
}
