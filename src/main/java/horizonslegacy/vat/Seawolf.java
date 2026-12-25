package horizonslegacy.vat;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;

/** A wolf at home in the water: it swims fast and never drowns (Thaumic Horizons' EntitySeawolf). */
public class Seawolf extends Wolf {
    private static final float STROKE = 0.025f;

    public Seawolf(EntityType<? extends Seawolf> type, Level level) {
        super(type, level);
        setPathfindingMalus(BlockPathTypes.WATER, 0f);
        setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0f);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && isInWater() && isPathFinding()) {
            moveRelative(STROKE, new Vec3(0, 0, 1));
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }
}
