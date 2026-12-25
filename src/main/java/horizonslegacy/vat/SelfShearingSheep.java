package horizonslegacy.vat;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.Level;

/** A sheep that drops its fleece by itself as soon as it has grown (Thaumic Horizons' EntitySelfShearingSheep). */
public class SelfShearingSheep extends Sheep {
    private static final int LOOK_TIME = 100;

    public SelfShearingSheep(EntityType<? extends SelfShearingSheep> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % LOOK_TIME == 0 && readyForShearing()) {
            shear(SoundSource.NEUTRAL);
        }
    }
}
