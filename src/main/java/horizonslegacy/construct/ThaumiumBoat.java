package horizonslegacy.construct;

import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidType;

/** The thaumium boat: floats on lava too and keeps those in it from burning (Thaumic Horizons' EntityBoatThaumium). */
public class ThaumiumBoat extends SwiftBoat {
    /** How long its protection lasts after getting out, and when it is renewed, in ticks. */
    private static final int PROTECTS = 20;
    private static final int RENEWED = 10;
    /** The thicker lava bears it higher than water does: just so high that none stands over its floor. */
    private static final double LAVA_LIFT = 0.03;
    /** From this speed it throws sparks of lava. */
    private static final double FAST = 0.2625;

    public ThaumiumBoat(EntityType<? extends ThaumiumBoat> type, Level level) {
        super(type, level, 0.5 / 0.35, ConstructContent.THAUMIUM_BOAT);
    }

    // ---- lava carries it ----

    @Override
    public boolean canBoatInFluid(FluidState state) {
        return state.is(FluidTags.LAVA) || super.canBoatInFluid(state);
    }

    @Override
    public boolean canBoatInFluid(FluidType type) {
        return type == ForgeMod.LAVA_TYPE.get() || super.canBoatInFluid(type);
    }

    /** Whoever sits in it is not in the lava round it. */
    @Override
    public boolean shouldUpdateFluidWhileRiding(FluidState state, Entity rider) {
        return !state.is(FluidTags.LAVA) && super.shouldUpdateFluidWhileRiding(state, rider);
    }

    private boolean onLava() {
        return level().getFluidState(blockPosition()).is(FluidTags.LAVA);
    }

    // ---- those in it ----

    @Override
    public void tick() {
        if (isControlledByLocalInstance() && onLava()) {
            setDeltaMovement(getDeltaMovement().add(0, LAVA_LIFT, 0));
        }
        super.tick();
        if (level().isClientSide) {
            sparks();
            return;
        }
        for (Entity rider : getPassengers()) {
            rider.clearFire();
            if (rider instanceof LivingEntity living) {
                MobEffectInstance protection = living.getEffect(MobEffects.FIRE_RESISTANCE);
                if (protection == null || protection.endsWithin(RENEWED)) {
                    living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, PROTECTS, 0, true, false, true));
                }
            }
        }
    }

    // ---- its looks and its item ----

    private void sparks() {
        Vec3 way = position().subtract(xo, yo, zo);
        double speed = way.horizontalDistance();
        if (speed < FAST || !onLava()) {
            return;
        }
        for (int i = 0; i < 1 + speed * 12; i++) {
            Vec3 out = new Vec3((random.nextDouble() - 0.5) * 1.6, 0, (random.nextDouble() - 0.5) * 2).yRot(-getYRot() * ((float) Math.PI / 180f));
            level().addParticle(ParticleTypes.LAVA, getX() + out.x, getY() + 0.1, getZ() + out.z, way.x, 0, way.z);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getPaddleSound() {
        SoundEvent sound = super.getPaddleSound();
        return sound == SoundEvents.BOAT_PADDLE_WATER && onLava() ? SoundEvents.LAVA_POP : sound;
    }
}
