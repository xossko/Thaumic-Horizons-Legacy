package horizonslegacy.vat;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;

/** A horse the vat brought back in the flesh: tamed, fed and ridden as in life, and hardier (Thaumic Horizons' zombie horse). */
public class UndeadHorse extends Horse implements InfusedCreature {
    private static final double HEALTH = 20;

    public UndeadHorse(EntityType<? extends UndeadHorse> type, Level level) {
        super(type, level);
    }

    @Override
    protected void randomizeAttributes(RandomSource random) {
        super.randomizeAttributes(random);
        harden();
    }

    @Override
    public void infusedFrom(LivingEntity former) {
        harden();
    }

    private void harden() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(getAttributeBaseValue(Attributes.MAX_HEALTH) + HEALTH);
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    public boolean canWearArmor() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ZOMBIE_HORSE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_HORSE_DEATH;
    }
}
