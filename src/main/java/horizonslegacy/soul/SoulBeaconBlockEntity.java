package horizonslegacy.soul;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The soul beacon's beam (Thaumic Horizons' TileSoulBeacon). Whom it brings back is kept with the player. */
public class SoulBeaconBlockEntity extends BlockEntity {
    /** Ticks the beam takes to its full height. */
    private static final int RISING = 40;

    // on a client: when the beam was last seen and since when it has risen
    private long seen = -RISING - 1;
    private long since;

    public SoulBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(SoulContent.SOUL_BEACON_ENTITY.get(), pos, state);
    }

    /** Called for every frame that shows the beam: how much of its height it has, from 0 to 1. */
    public float height(long time, float partialTick) {
        if (time - seen > RISING || time < seen) {
            since = time;
        }
        seen = time;
        return Mth.clamp((time - since + partialTick) / RISING, 0f, 1f);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
