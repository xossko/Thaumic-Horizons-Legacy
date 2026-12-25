package horizonslegacy.planar;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;

/** A slime of living meat (Thaumic Horizons' EntityMeatSlime). */
public class MeatSlime extends Slime {
    public MeatSlime(EntityType<? extends MeatSlime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return DustParticleOptions.REDSTONE;
    }
}
