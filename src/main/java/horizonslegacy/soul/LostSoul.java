package horizonslegacy.soul;

import horizonslegacy.core.Effects;
import horizonslegacy.vat.VatSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyIds;

/** A soul without a body: it wanders about, and nothing in the world can hurt it (Thaumic Horizons' EntitySoul). */
public class LostSoul extends FlyingMob implements Enemy {
    private static final double WANDER = 16;
    /** A place farther than this is given up. */
    private static final double LOST = 60;
    private static final double PUSH = 0.1;
    /** How far above the ground it dares to go. */
    private static final int HEIGHT = 10;
    private static final int LIGHT = 0x00FFFF;

    private Vec3 goal;
    private int rest;

    public LostSoul(EntityType<? extends LostSoul> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    // ---- wandering ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (goal == null || goal.distanceToSqr(position()) < 1 || goal.distanceToSqr(position()) > LOST * LOST) {
            goal = position().add(new Vec3(random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1).scale(WANDER));
        }
        if (rest-- <= 0) {
            rest += 2 + random.nextInt(5);
            if (reachable(goal)) {
                setDeltaMovement(getDeltaMovement().add(goal.subtract(position()).normalize().scale(PUSH)));
            } else {
                goal = null;
            }
        }
        Vec3 way = getDeltaMovement();
        setYRot(-(float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG));
        yBodyRot = getYRot();
    }

    /** Whether nothing stands between it and a place in the air, not far above the ground. */
    private boolean reachable(Vec3 place) {
        BlockPos end = BlockPos.containing(place);
        if (!level().isLoaded(end) || !level().getWorldBorder().isWithinBounds(end) || !level().getFluidState(end).isEmpty()) {
            return false;
        }
        Vec3 way = place.subtract(position());
        int steps = Mth.ceil(way.length());
        AABB body = getBoundingBox();
        for (int i = 1; i <= steps; i++) {
            if (!level().noCollision(this, body.move(way.scale(i / (double) steps)))) {
                return false;
            }
        }
        for (int down = 0; down <= HEIGHT; down++) {
            if (!level().getBlockState(end.below(down)).isAir()) {
                return true;
            }
        }
        return false;
    }

    // ---- what it is ----

    /** Only what ends everything ends it: the void and a command. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    /** Golems and the like leave alone what they cannot hurt. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    // ---- to the eye and ear ----

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && isAlive() && random.nextBoolean()) {
            Effects.wispNear(level(), getBoundingBox().getCenter(), 0.7, 0.1f, LIGHT);
        }
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (!level().isClientSide) {
            Effects.burst(level(), getBoundingBox().getCenter(), 1f);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return VatSounds.of(LegacyIds.Sounds.WISPLIVE);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.LAVA_EXTINGUISH;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return VatSounds.of(LegacyIds.Sounds.WISPDEAD);
    }

    @Override
    protected float getSoundVolume() {
        return 0.25f;
    }
}
