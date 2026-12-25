package horizonslegacy.planar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Of the three spikes (Thaumic Horizons' TileSpike). */
public class SpikeBlockEntity extends BlockEntity {
    public SpikeBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.SPIKE_ENTITY.get(), pos, state);
    }
}
