package horizonslegacy.construct;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The essentia dynamo: burns essentia from below into vis for the vis network (Thaumic Horizons' BlockEssentiaDynamo). */
public class EssentiaDynamoBlock extends MachineBlock {
    public EssentiaDynamoBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaDynamoBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ConstructContent.ESSENTIA_DYNAMO_ENTITY.get(),
                level.isClientSide ? DynamoBlockEntity::clientTick : DynamoBlockEntity::serverTick);
    }
}
