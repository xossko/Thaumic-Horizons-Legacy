package horizonslegacy.planar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The wall round a pocket plane, behind which there is nothing (Thaumic Horizons' BlockVoid). */
public class PlanarBoundaryBlock extends Block {
    public PlanarBoundaryBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }
}
