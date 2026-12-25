package horizonslegacy.planar;

import horizonslegacy.core.FacingMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.node.AuraNode;

/** What a node monitor sees (Thaumic Horizons' TileNodeMonitor). */
public class NodeMonitorBlockEntity extends ShownBlockEntity {
    private static final int BLINK = 15;
    /** So little left of an aspect sets it off. */
    private static final int LOW = 1;

    private boolean low;
    private int turned;
    private int blinking;

    public NodeMonitorBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.NODE_MONITOR_ENTITY.get(), pos, state);
    }

    /** Whether an aspect of its node is at an end. */
    public boolean low() {
        return low;
    }

    /** Degrees it has turned; it stands still while an aspect is {@link #low}. */
    public float turned(float partial) {
        return low ? turned : turned + partial;
    }

    /** Whether the warning is on the screen at this moment. */
    public boolean warning() {
        return low && blinking / BLINK % 2 == 1;
    }

    /** The amounts of the node or ethereal shard at a place, or null when there is none. */
    @Nullable
    static int[] amounts(Level level, BlockPos pos) {
        AuraNode node = ThaumicLegacyApi.nodes().at(level, pos);
        if (node != null) {
            return node.order().stream().mapToInt(node::current).toArray();
        }
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof EtherealShardBlockEntity shard) {
            return shard.limits().aspects().stream().mapToInt(shard::amount).toArray();
        }
        return null;
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, NodeMonitorBlockEntity monitor) {
        if (monitor.low) {
            monitor.blinking++;
        } else {
            monitor.blinking = 0;
            monitor.turned = (monitor.turned + 1) % 360;
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, NodeMonitorBlockEntity monitor) {
        BlockPos node = pos.relative(state.getValue(FacingMachineBlock.FACING).getOpposite());
        if (!level.isLoaded(node)) {
            return;
        }
        int[] amounts = amounts(level, node);
        if (amounts == null) {
            level.destroyBlock(pos, true);
            return;
        }
        boolean now = false;
        for (int amount : amounts) {
            now |= amount <= LOW;
        }
        if (now != monitor.low) {
            monitor.low = now;
            monitor.changed();
            ((NodeMonitorBlock) state.getBlock()).tellNeighbours(level, pos);
        }
    }

    @Override
    protected void saveShown(CompoundTag tag) {
        tag.putBoolean("low", low);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        low = tag.getBoolean("low");
    }
}
