package horizonslegacy.planar;

import horizonslegacy.core.FacingMachineBlock;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.node.AuraNode;
import thaumiclegacy.api.node.NodeType;
import thaumiclegacy.api.wand.WandTarget;

/** The beam of an attenuator and the node or vortex it holds (Thaumic Horizons' TileVortexStabilizer). */
public class VortexAttenuatorBlockEntity extends ShownBlockEntity implements WandTarget {
    /** How far the beam goes. */
    public static final int REACH = 10;
    private static final int LOOK_EVERY = 5;

    private boolean powered;
    private boolean checked;
    /** How many blocks away the beam ends. */
    private int end = REACH;
    /** The node or vortex it holds. */
    @Nullable
    private BlockPos target;
    /** The node held, and the type it goes back to; null for a vortex. */
    @Nullable
    private String node;
    @Nullable
    private NodeType before;

    public VortexAttenuatorBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.VORTEX_ATTENUATOR_ENTITY.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(FacingMachineBlock.FACING);
    }

    /** Whether the beam is on. */
    public boolean powered() {
        return powered;
    }

    public int end() {
        return end;
    }

    /** The node or vortex the beam holds, or null. */
    @Nullable
    public BlockPos target() {
        return target;
    }

    void checkPower() {
        boolean now = level.hasNeighborSignal(worldPosition);
        if (now != powered) {
            powered = now;
            changed();
        }
        checked = true;
    }

    // ---- every tick ----

    static void serverTick(Level level, BlockPos pos, BlockState state, VortexAttenuatorBlockEntity attenuator) {
        if (!attenuator.checked) {
            attenuator.checkPower();
        }
        if (level.getGameTime() % LOOK_EVERY == 0) {
            attenuator.look((ServerLevel) level);
        }
    }

    private void look(ServerLevel level) {
        if (!powered) {
            if (target != null) {
                release();
                changed();
            }
            return;
        }
        Vec3 from = Vec3.atCenterOf(worldPosition);
        Vec3 to = from.add(Vec3.atLowerCornerOf(facing().getNormal()).scale(REACH));
        int length = REACH;
        BlockPos found = null;
        for (int i = 1; i <= REACH; i++) {
            BlockPos pos = worldPosition.relative(facing(), i);
            if (!level.isLoaded(pos)) {
                return; // what lies there is not known: it goes on as before
            }
            if (ThaumicLegacyApi.nodes().at(level, pos) != null || level.getBlockEntity(pos) instanceof PlanarVortexBlockEntity) {
                found = pos;
            }
            BlockState state = level.getBlockState(pos);
            if (found != null || !state.isAir() && state.getShape(level, pos).clip(from, to, pos) != null) {
                length = i;
                break;
            }
        }
        if (!Objects.equals(found, target)) {
            release();
            target = found;
            end = length;
            changed();
        } else if (end != length) {
            end = length;
            changed();
        }
        if (target != null) {
            hold(level);
        }
    }

    private void hold(ServerLevel level) {
        AuraNode held = ThaumicLegacyApi.nodes().at(level, target);
        if (held == null) {
            node = null;
            before = null;
            if (level.getBlockEntity(target) instanceof PlanarVortexBlockEntity vortex) {
                vortex.hold(worldPosition);
            }
        } else if (!held.identity().equals(node)) {
            VortexAttenuatorBlockEntity other = other(level);
            before = other != null && other.before != null ? other.before : held.type();
            node = held.identity();
            held.setType(NodeType.NORMAL);
            setChanged();
        }
    }

    /** Lets go of what it holds: a node gets its nature back unless another beam still lies on it. */
    void release() {
        if (target != null && before != null && level instanceof ServerLevel here && other(here) == null) {
            AuraNode held = ThaumicLegacyApi.nodes().at(here, target);
            if (held != null && held.identity().equals(node)) {
                held.setType(before);
            }
        }
        target = null;
        node = null;
        before = null;
        setChanged();
    }

    /** Another attenuator that holds the same node. */
    @Nullable
    private VortexAttenuatorBlockEntity other(ServerLevel level) {
        for (Direction side : Direction.values()) {
            for (int i = 1; i <= REACH; i++) {
                BlockPos pos = target.relative(side, i);
                if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof VortexAttenuatorBlockEntity other && other != this
                        && target.equals(other.target)) {
                    return other;
                }
            }
        }
        return null;
    }

    /** A wand turns it to the side it touches. */
    @Override
    public InteractionResult onWand(UseOnContext context) {
        if (level instanceof ServerLevel here) {
            level.setBlock(worldPosition, getBlockState().setValue(FacingMachineBlock.FACING, context.getClickedFace()), Block.UPDATE_ALL);
            sound(here, LegacyIds.Sounds.TOOL, 0.5f, 0.9f + here.random.nextFloat() * 0.2f);
        }
        return InteractionResult.sidedSuccess(level != null && level.isClientSide);
    }

    // ---- saving and showing ----

    @Override
    protected void saveShown(CompoundTag tag) {
        tag.putBoolean("powered", powered);
        tag.putInt("end", end);
        if (target != null) {
            tag.put("target", NbtUtils.writeBlockPos(target));
        }
        if (node != null && before != null) {
            tag.putString("node", node);
            tag.putString("before", before.name());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        powered = tag.getBoolean("powered");
        end = tag.contains("end") ? tag.getInt("end") : REACH;
        target = tag.contains("target") ? NbtUtils.readBlockPos(tag.getCompound("target")) : null;
        node = tag.contains("node") ? tag.getString("node") : null;
        before = null;
        for (NodeType type : NodeType.values()) {
            if (type.name().equals(tag.getString("before"))) {
                before = type;
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        Vec3 way = Vec3.atLowerCornerOf(facing().getNormal()).scale(end);
        return new AABB(worldPosition).expandTowards(way).inflate(1);
    }
}
