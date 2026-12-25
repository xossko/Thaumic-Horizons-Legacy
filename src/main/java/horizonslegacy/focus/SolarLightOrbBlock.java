package horizonslegacy.focus;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** An orb of the focus's solar upgrade, which burns the undead that touch it (Thaumic Horizons' BlockLightSolar). */
public class SolarLightOrbBlock extends LightOrbBlock {
    private static final int BURNS = 5;

    public SolarLightOrbBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity creature && creature.getMobType() == MobType.UNDEAD) {
            creature.setSecondsOnFire(BURNS);
        }
    }
}
