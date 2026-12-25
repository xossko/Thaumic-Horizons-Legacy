package horizonslegacy.planar;

import horizonslegacy.core.Effects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import thaumiclegacy.api.LegacyIds;

/** A slime full of lightning: it strikes back at whoever hurt it for as long as it remembers them (Thaumic Horizons' EntityVoltSlime). */
public class VoltSlime extends Slime {
    private static final int STRIKE_TIME = 2;
    private static final float DAMAGE = 0.5f;
    private static final double REACH = 32;

    public VoltSlime(EntityType<? extends VoltSlime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.ENCHANTED_HIT;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        LivingEntity foe = getLastHurtByMob();
        if (level().isClientSide || !isAlive() || tickCount % STRIKE_TIME != 0 || foe == null || !foe.isAlive() || foe.level() != level()
                || distanceToSqr(foe) > REACH * REACH) {
            return;
        }
        foe.hurt(damageSources().magic(), DAMAGE);
        Effects.arc(level(), getBoundingBox().getCenter(), foe.getBoundingBox().getCenter(), 0.2f, 0.8f, 0.8f, 1f);
        SoundEvent zap = BuiltInRegistries.SOUND_EVENT.get(LegacyIds.Sounds.ZAP);
        if (zap != null) {
            playSound(zap, 1f, 1f + (random.nextFloat() - random.nextFloat()) * 0.2f);
        }
    }
}
