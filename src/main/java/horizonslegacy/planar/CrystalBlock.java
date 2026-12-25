package horizonslegacy.planar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The crystals of a pocket plane, clear as glass; the deep one shines (Thaumic Horizons' BlockCrystal and BlockCrystalDeep). */
public class CrystalBlock extends HalfTransparentBlock {
    private final boolean dims;

    /** @param dims whether the block takes a level of the light that falls through it */
    public CrystalBlock(boolean dims, Properties properties) {
        super(properties);
        this.dims = dims;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1f;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !dims;
    }
}
