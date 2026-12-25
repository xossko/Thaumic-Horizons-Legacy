package horizonslegacy.planar;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;

/** A slime of quicksilver (Thaumic Horizons' EntityMercurialSlime). */
public class MercurialSlime extends Slime {
    public MercurialSlime(EntityType<? extends MercurialSlime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.ITEM_SNOWBALL;
    }
}
