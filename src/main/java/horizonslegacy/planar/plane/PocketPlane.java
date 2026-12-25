package horizonslegacy.planar.plane;

import com.mojang.logging.LogUtils;
import java.lang.ref.SoftReference;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.aspect.AspectList;

/** One pocket plane: what it was made of, where it lies and which ways lead into it. The records are {@link PocketPlanes}'s. */
public final class PocketPlane {
    /** The height of every plane's middle, the ground before the vortex. */
    public static final int CENTRE_Y = 128;
    /** The planes' middles stand this far apart, both ways. */
    public static final int SPACING = 512;
    /** The gateways a plane has room for: south, north, east and west of the middle. */
    public static final int GATES = 4;
    private static final Direction[] SIDES = {Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST};

    private final int id;
    private final int cellX;
    private final int cellZ;
    private final long seed;
    private final String owner;
    private final String name;
    private final PlaneTraits traits;
    /** The vortex this plane was opened from; its place stays known after the vortex is gone. */
    private final GlobalPos door;
    private boolean doorLost;
    /** The receptacles of the open gateways. */
    private final GlobalPos[] gates = new GlobalPos[GATES];
    /** Whether the curtain of a gateway stands in the plane's wall. */
    private final boolean[] built = new boolean[GATES];
    private SoftReference<PlanePlan> plan = new SoftReference<>(null);

    PocketPlane(int id, int cellX, int cellZ, long seed, String owner, String name, AspectList aspects, GlobalPos door) {
        this.id = id;
        this.cellX = cellX;
        this.cellZ = cellZ;
        this.seed = seed;
        this.owner = owner;
        this.name = name;
        this.traits = new PlaneTraits(aspects);
        this.door = door;
    }

    public int id() {
        return id;
    }

    public long cell() {
        return cell(cellX, cellZ);
    }

    /** The key of the square of land around a place that at most one plane lies in. */
    static long cellAt(int x, int z) {
        return cell(Math.floorDiv(x + SPACING / 2, SPACING), Math.floorDiv(z + SPACING / 2, SPACING));
    }

    static long cell(int cellX, int cellZ) {
        return (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
    }

    public PlaneTraits traits() {
        return traits;
    }

    public long seed() {
        return seed;
    }

    public int radius() {
        return traits.radius();
    }

    /** The middle block of the platform, under the vortex. */
    public BlockPos centre() {
        return new BlockPos(cellX * SPACING, CENTRE_Y, cellZ * SPACING);
    }

    /** Where the plane's own vortex hangs. */
    public BlockPos vortex() {
        return centre().above();
    }

    /** The plane's name: the one its pearl bore, or its maker's. */
    public Component name() {
        return name.isEmpty() ? Component.translatable("horizonslegacy.pocket_plane.of", owner) : Component.literal(name);
    }

    /** The plan of its land, made when it is asked for. Any thread. */
    synchronized PlanePlan plan() {
        PlanePlan made = plan.get();
        if (made == null) {
            made = new PlanePlan(this);
            plan = new SoftReference<>(made);
        }
        return made;
    }

    /** How far a place is from the middle, in blocks. */
    public double distance(double x, double y, double z) {
        BlockPos centre = centre();
        return Math.sqrt(Mth.square(x - centre.getX() - 0.5) + Mth.square(y - centre.getY() - 0.5) + Mth.square(z - centre.getZ() - 0.5));
    }

    // ---- the ways in ----

    public GlobalPos door() {
        return door;
    }

    /** Whether the vortex outside is gone for good. */
    public boolean doorLost() {
        return doorLost;
    }

    void loseDoor() {
        doorLost = true;
    }

    /** The way from the middle to a gateway. */
    public static Direction side(int gate) {
        return SIDES[gate];
    }

    /** The lowest middle block of a gateway's curtain, in the plane's wall. */
    public BlockPos gate(int gate) {
        return centre().above().relative(side(gate), radius());
    }

    /** The receptacle outside that holds this gateway open. */
    @Nullable
    public GlobalPos receptacle(int gate) {
        return gates[gate];
    }

    /** The number of the first gateway that nobody uses, or -1. */
    public int freeGate() {
        return Arrays.asList(gates).indexOf(null);
    }

    void receptacle(int gate, @Nullable GlobalPos receptacle) {
        gates[gate] = receptacle;
    }

    boolean built(int gate) {
        return built[gate];
    }

    void built(int gate, boolean stands) {
        built[gate] = stands;
    }

    /** Whether the plane's wall still has to follow what was opened or closed outside. */
    boolean unfinished() {
        for (int gate = 0; gate < GATES; gate++) {
            if (built[gate] != (gates[gate] != null)) {
                return true;
            }
        }
        return false;
    }

    // ---- saving ----

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("cell_x", cellX);
        tag.putInt("cell_z", cellZ);
        tag.putLong("seed", seed);
        tag.putString("owner", owner);
        tag.putString("name", name);
        tag.put("aspects", traits.aspects().save());
        tag.put("door", save(door));
        tag.putBoolean("door_lost", doorLost);
        CompoundTag open = new CompoundTag();
        for (int gate = 0; gate < GATES; gate++) {
            if (gates[gate] != null) {
                open.put(Integer.toString(gate), save(gates[gate]));
            }
        }
        tag.put("gates", open);
        byte[] standing = new byte[GATES];
        for (int gate = 0; gate < GATES; gate++) {
            standing[gate] = (byte) (built[gate] ? 1 : 0);
        }
        tag.putByteArray("built", standing);
        return tag;
    }

    static PocketPlane load(int id, CompoundTag tag) {
        PocketPlane plane = new PocketPlane(id, tag.getInt("cell_x"), tag.getInt("cell_z"), tag.getLong("seed"), tag.getString("owner"),
                tag.getString("name"), AspectList.load(tag.getList("aspects", Tag.TAG_COMPOUND)),
                load(tag.getCompound("door")).orElse(GlobalPos.of(net.minecraft.world.level.Level.OVERWORLD, BlockPos.ZERO)));
        plane.doorLost = tag.getBoolean("door_lost");
        CompoundTag open = tag.getCompound("gates");
        byte[] standing = tag.getByteArray("built");
        for (int gate = 0; gate < GATES; gate++) {
            plane.gates[gate] = open.contains(Integer.toString(gate)) ? load(open.getCompound(Integer.toString(gate))).orElse(null) : null;
            plane.built[gate] = gate < standing.length && standing[gate] != 0;
        }
        return plane;
    }

    private static Tag save(GlobalPos place) {
        return GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, place).getOrThrow(false, LogUtils.getLogger()::error);
    }

    private static Optional<GlobalPos> load(CompoundTag tag) {
        return GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial(LogUtils.getLogger()::error);
    }
}
