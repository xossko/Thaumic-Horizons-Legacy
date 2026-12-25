package horizonslegacy.planar.plane;

import horizonslegacy.planar.PlanarContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.aspect.AspectList;

/**
 * Every pocket plane of the world, saved with the overworld. The chunk workers ask it what lies where, so its tables may be read from
 * any thread; planes are added and changed on the server's thread.
 */
public final class PocketPlanes extends SavedData {
    private static final String FILE = "horizonslegacy_pocket_planes";
    private final List<PocketPlane> planes = Collections.synchronizedList(new ArrayList<>());
    private final Map<Long, PocketPlane> byCell = new ConcurrentHashMap<>();
    /** Squares of land whose chunks were made before a plane came to them: they stay empty for ever, so no plane may be put there. */
    private final Set<Long> spoilt = ConcurrentHashMap.newKeySet();
    private final PlaneTravel travel = new PlaneTravel(this);

    public static PocketPlanes of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PocketPlanes::load, PocketPlanes::new, FILE);
    }

    /** The dimension the planes lie in; null when the world has lost it. */
    @Nullable
    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(PlanarContent.POCKET_PLANE);
    }

    public static boolean isPocketPlane(Level level) {
        return level.dimension() == PlanarContent.POCKET_PLANE;
    }

    private static PocketPlanes load(CompoundTag tag) {
        PocketPlanes loaded = new PocketPlanes();
        ListTag list = tag.getList("planes", Tag.TAG_COMPOUND);
        for (int id = 0; id < list.size(); id++) {
            loaded.add(PocketPlane.load(id, list.getCompound(id)));
        }
        for (long cell : tag.getLongArray("spoilt")) {
            loaded.spoilt.add(cell);
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (PocketPlane plane : all()) {
            list.add(plane.save());
        }
        tag.put("planes", list);
        tag.putLongArray("spoilt", spoilt.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    private void add(PocketPlane plane) {
        planes.add(plane);
        byCell.put(plane.cell(), plane);
    }

    // ---- questions ----

    public List<PocketPlane> all() {
        synchronized (planes) {
            return List.copyOf(planes);
        }
    }

    /** The plane of that number; null when there is none. */
    @Nullable
    public PocketPlane get(int id) {
        return id >= 0 && id < planes.size() ? planes.get(id) : null;
    }

    /** The plane whose square of land the place is in; the place may be outside its wall. Any thread. */
    @Nullable
    public PocketPlane at(int x, int z) {
        return byCell.get(PocketPlane.cellAt(x, z));
    }

    @Nullable
    public PocketPlane at(BlockPos pos) {
        return at(pos.getX(), pos.getZ());
    }

    public PlaneTravel travel() {
        return travel;
    }

    // ---- changes ----

    /** A chunk of land without a plane was made here. Any thread. */
    void madeEmpty(int x, int z) {
        if (spoilt.add(PocketPlane.cellAt(x, z))) {
            setDirty();
        }
    }

    /**
     * Makes a plane. Its land comes chunk by chunk as somebody nears it; the chunks round its middle are asked for at once.
     *
     * @param door the vortex it opens from
     * @param owner the maker's name
     * @param name the name the pearl bore, or nothing
     */
    public PocketPlane open(MinecraftServer server, AspectList aspects, GlobalPos door, String owner, String name) {
        int cellX = 0;
        int cellZ = 0;
        // outwards in a square spiral, so that a small world border holds as many as it can
        for (int step = 0; byCell.containsKey(PocketPlane.cell(cellX, cellZ)) || spoilt.contains(PocketPlane.cell(cellX, cellZ)); step++) {
            int[] next = spiral(step + 1);
            cellX = next[0];
            cellZ = next[1];
        }
        PocketPlane plane = new PocketPlane(planes.size(), cellX, cellZ, server.overworld().getRandom().nextLong(), owner, name, aspects, door);
        add(plane);
        setDirty();
        ServerLevel level = level(server);
        if (level != null) {
            PlaneTravel.awaken(level, plane.vortex());
        }
        return plane;
    }

    /** The step-th square of a spiral round the origin. */
    static int[] spiral(int step) {
        int ring = (int) Math.ceil((Math.sqrt(step + 1) - 1) / 2);
        if (ring == 0) {
            return new int[] {0, 0};
        }
        int side = 2 * ring;
        int along = step - (2 * ring - 1) * (2 * ring - 1);
        int part = along % side;
        return switch (along / side) {
            case 0 -> new int[] {ring, -ring + 1 + part};
            case 1 -> new int[] {ring - 1 - part, ring};
            case 2 -> new int[] {-ring, ring - 1 - part};
            default -> new int[] {-ring + 1 + part, -ring};
        };
    }

    /** The vortex the plane was opened from is gone: the way out goes on working, to where it was. */
    public void loseDoor(int id) {
        PocketPlane plane = get(id);
        if (plane != null && !plane.doorLost()) {
            plane.loseDoor();
            setDirty();
        }
    }

    /** Opens a gateway of the plane to a receptacle; the number of it, or -1 when all are taken. */
    public int openGate(PocketPlane plane, GlobalPos receptacle) {
        int gate = plane.freeGate();
        if (gate >= 0) {
            plane.receptacle(gate, receptacle);
            setDirty();
        }
        return gate;
    }

    /** Closes the gateway if that receptacle still holds it. */
    public void closeGate(int id, int gate, GlobalPos receptacle) {
        PocketPlane plane = get(id);
        if (plane != null && gate >= 0 && gate < PocketPlane.GATES && receptacle.equals(plane.receptacle(gate))) {
            plane.receptacle(gate, null);
            setDirty();
        }
    }

    /** Once a server tick. */
    void tick(MinecraftServer server) {
        ServerLevel level = level(server);
        if (level != null) {
            for (int i = 0; i < planes.size(); i++) {
                PocketPlane plane = planes.get(i);
                if (plane.unfinished() && PlaneGates.follow(level, plane)) {
                    setDirty();
                }
            }
        }
        travel.tick(server);
    }
}
