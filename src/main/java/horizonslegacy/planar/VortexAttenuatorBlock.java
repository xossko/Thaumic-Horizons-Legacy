package horizonslegacy.planar;

import horizonslegacy.core.FacingMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The vortex attenuator: holds a hungry node or a vortex in check (Thaumic Horizons' BlockVortexStabilizer). */
public class VortexAttenuatorBlock extends FacingMachineBlock {
    public VortexAttenuatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VortexAttenuatorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, PlanarContent.VORTEX_ATTENUATOR_ENTITY.get(), VortexAttenuatorBlockEntity::serverTick);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof VortexAttenuatorBlockEntity attenuator) {
            attenuator.checkPower();
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof VortexAttenuatorBlockEntity attenuator) {
            attenuator.release();
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
