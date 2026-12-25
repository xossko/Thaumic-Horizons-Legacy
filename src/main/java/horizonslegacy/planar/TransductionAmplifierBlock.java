package horizonslegacy.planar;

import horizonslegacy.core.FacingMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The transduction amplifier: raises an energised node's output (Thaumic Horizons' BlockTransductionAmplifier). */
public class TransductionAmplifierBlock extends FacingMachineBlock {
    public TransductionAmplifierBlock(Properties properties) {
        super(properties);
    }

    /** Its renderer draws all of it. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransductionAmplifierBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PlanarContent.TRANSDUCTION_AMPLIFIER_ENTITY.get(),
                level.isClientSide ? TransductionAmplifierBlockEntity::clientTick : TransductionAmplifierBlockEntity::serverTick);
    }

    /** Only against one of the four sides of an energized node. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face.getAxis().isVertical() || ThaumicLegacyApi.nodes().energized(context.getLevel(), context.getClickedPos().relative(face.getOpposite())) == null) {
            return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof TransductionAmplifierBlockEntity amplifier) {
            amplifier.takeBack();
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
