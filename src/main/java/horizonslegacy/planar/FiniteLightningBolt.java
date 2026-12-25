package horizonslegacy.planar;

import horizonslegacy.construct.AnimatedGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;

/** A bolt that reaches from a cloud to the ground and no higher (Thaumic Horizons' EntityLightningBoltFinite). */
public class FiniteLightningBolt extends LightningBolt {
    private static final EntityDataAccessor<Integer> LENGTH = SynchedEntityData.defineId(FiniteLightningBolt.class, EntityDataSerializers.INT);

    /** What the struck block becomes: masterless and mad for a minute. */
    private static final AnimatedGolem.Making FURIOUS = new AnimatedGolem.Making(1200, true, false);

    /** Whether it wakes the block it strikes. */
    private boolean rousing;

    public FiniteLightningBolt(EntityType<? extends FiniteLightningBolt> type, Level level) {
        super(type, level);
    }

    /** A bolt into this block out of a cloud so many blocks over it. */
    public static void strike(ServerLevel level, BlockPos ground, int length, boolean rousing) {
        FiniteLightningBolt bolt = PlanarContent.FINITE_LIGHTNING_BOLT.get().create(level);
        if (bolt != null) {
            bolt.moveTo(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5);
            bolt.entityData.set(LENGTH, length);
            bolt.rousing = rousing;
            level.addFreshEntity(bolt);
        }
    }

    /** Blocks from the ground to its cloud. */
    public int length() {
        return entityData.get(LENGTH);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LENGTH, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (rousing && level() instanceof ServerLevel level) {
            rousing = false;
            AnimatedGolem.animate(level, blockPosition().below(), null, FURIOUS, () -> true);
        }
    }
}
