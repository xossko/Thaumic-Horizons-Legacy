package horizonslegacy.planar;

import horizonslegacy.core.FacingMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The node monitor: watches a node's vis and gives a redstone signal when it runs low (Thaumic Horizons' BlockNodeMonitor). */
public class NodeMonitorBlock extends FacingMachineBlock {
    public NodeMonitorBlock(Properties properties) {
        super(properties);
    }

    /** Its renderer draws all of it. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NodeMonitorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PlanarContent.NODE_MONITOR_ENTITY.get(),
                level.isClientSide ? NodeMonitorBlockEntity::clientTick : NodeMonitorBlockEntity::serverTick);
    }

    /** Only against a node. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos node = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        return NodeMonitorBlockEntity.amounts(context.getLevel(), node) == null ? null : super.getStateForPlacement(context);
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof NodeMonitorBlockEntity monitor && monitor.low() ? 15 : 0;
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return getSignal(state, level, pos, side);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        boolean low = !next.is(this) && level.getBlockEntity(pos) instanceof NodeMonitorBlockEntity monitor && monitor.low();
        super.onRemove(state, level, pos, next, moved);
        if (low) {
            tellNeighbours(level, pos);
        }
    }

    /** Its signal has changed for the blocks round it and for those behind them. */
    void tellNeighbours(Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, this);
        for (Direction side : Direction.values()) {
            level.updateNeighborsAt(pos.relative(side), this);
        }
    }
}
