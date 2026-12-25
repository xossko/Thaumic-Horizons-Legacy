package horizonslegacy.planar;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The teleological recombinator: turns a node's aspects into others (Thaumic Horizons' BlockRecombinator). */
public class RecombinatorBlock extends MachineBlock {
    public RecombinatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RecombinatorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PlanarContent.RECOMBINATOR_ENTITY.get(),
                level.isClientSide ? RecombinatorBlockEntity::clientTick : RecombinatorBlockEntity::serverTick);
    }
}
