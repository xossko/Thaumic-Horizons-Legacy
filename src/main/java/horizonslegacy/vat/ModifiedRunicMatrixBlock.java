package horizonslegacy.vat;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** The matrix that infuses what a vat holds: it stands on the middle of the vat's lid and nowhere else (Thaumic Horizons' BlockModifiedMatrix). */
public class ModifiedRunicMatrixBlock extends MachineBlock {
    public ModifiedRunicMatrixBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ModifiedRunicMatrixBlockEntity(pos, state);
    }

    /** Its eight cubes are drawn one by one, as they move. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(VatContent.VAT_CASING.get()) && below.getValue(VatCasingBlock.HALF) == Half.TOP && below.getValue(VatCasingBlock.SPOT) == VatSpot.CENTER;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState next, LevelAccessor level, BlockPos pos, BlockPos nextPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, next, level, pos, nextPos);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1f;
    }

    /** An infusion that loses its matrix loses its subject. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!level.isClientSide && !state.is(next.getBlock()) && level.getBlockEntity(pos.below()) instanceof VatBlockEntity vat && vat.mode() == VatMode.INFUSING) {
            vat.killSubject();
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
