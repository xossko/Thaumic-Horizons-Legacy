package horizonslegacy.vat;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.jetbrains.annotations.Nullable;

/** A horse that steps through space where others jump (Thaumic Horizons' EntityEndersteed). */
public class Endersteed extends Horse {
    private static final UUID SWIFT = UUID.fromString("5f0a7a14-3c0e-4c0b-9a55-6f7c1d1f8a01");
    private static final UUID SPRINGY = UUID.fromString("5f0a7a14-3c0e-4c0b-9a55-6f7c1d1f8a02");
    private static final UUID STURDY = UUID.fromString("5f0a7a14-3c0e-4c0b-9a55-6f7c1d1f8a03");
    /** How much of the jump bar carries it one block on. */
    private static final double POWER_PER_BLOCK = 7;
    private static final int FULL_POWER = 100;
    /** The least ticks between two steps: the bar cannot be charged faster. */
    private static final int REST = 5;
    /** How long news of the place it has left may still come from its rider's game. */
    private static final int LATE_NEWS = 20;
    private static final int GLIMMERS = 16;

    private int lastStep = -LATE_NEWS;
    private Vec3 left = Vec3.ZERO;
    private Vec3 arrived = Vec3.ZERO;

    public Endersteed(EntityType<? extends Endersteed> type, Level level) {
        super(type, level);
        strengthen(Attributes.MOVEMENT_SPEED, SWIFT, 0.1);
        strengthen(Attributes.JUMP_STRENGTH, SPRINGY, 0.25);
        strengthen(Attributes.MAX_HEALTH, STURDY, 4);
    }

    /** A share of what the horse had by nature on top of it. It is never saved, for it always comes with the creature. */
    private void strengthen(Attribute attribute, UUID id, double share) {
        getAttribute(attribute).addTransientModifier(new AttributeModifier(id, "Endersteed", share, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    @Nullable
    @Override
    @SuppressWarnings("deprecation")
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group,
            @Nullable net.minecraft.nbt.CompoundTag tag) {
        SpawnGroupData made = super.finalizeSpawn(level, difficulty, reason, group, tag);
        setHealth(getMaxHealth());
        return made;
    }

    // ---- stepping ----

    /** The rider's game has let go of the jump bar: nothing jumps there, the server takes the step. */
    @Override
    public void onPlayerJump(int power) {
    }

    @Override
    public void handleStartJump(int power) {
        if (level() instanceof ServerLevel level && tickCount - lastStep >= REST) {
            leap(level, Mth.clamp(power, 0, FULL_POWER));
        }
    }

    /** What a jump of the given power (0 to 100) does. */
    protected void leap(ServerLevel level, int power) {
        step(level, position().add(Vec3.directionFromRotation(0f, getYRot()).scale(power / POWER_PER_BLOCK)));
    }

    /** Takes horse and rider to the place, or to the first room over the ground there; false when there is none. */
    protected boolean step(ServerLevel level, Vec3 to) {
        EntityTeleportEvent.EnderEntity event = ForgeEventFactory.onEnderTeleport(this, to.x, to.y, to.z);
        if (event.isCanceled()) {
            return false;
        }
        Vec3 place = standing(level, new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ()));
        if (place == null) {
            return false;
        }
        left = position();
        arrived = place;
        lastStep = tickCount;
        teleportTo(place.x, place.y, place.z);
        getSelfAndPassengers().forEach(Entity::resetFallDistance);
        if (getControllingPassenger() instanceof ServerPlayer rider) {
            rider.connection.send(new ClientboundMoveVehiclePacket(this)); // the rider's game moves the horse and must be told
        }
        for (int i = 0; i < GLIMMERS; i++) {
            Vec3 at = left.lerp(arrived, i / (GLIMMERS - 1.0)).add(0, getBbHeight() / 2, 0);
            level.sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 8, getBbWidth() / 2, getBbHeight() / 4, getBbWidth() / 2, 0.1);
        }
        level.playSound(null, left.x, left.y, left.z, SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 1f, 1f);
        playSound(SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
        return true;
    }

    /** The lowest free place over ground from three blocks below to three above, or null. */
    @Nullable
    private Vec3 standing(ServerLevel level, Vec3 to) {
        int base = Mth.floor(to.y);
        boolean ground = false;
        for (int y = base - 3; y < base + 4; y++) {
            BlockPos below = BlockPos.containing(to.x, y - 1, to.z);
            if (!level.isLoaded(below)) {
                return null;
            }
            ground |= level.getBlockState(below).blocksMotion();
            Vec3 place = new Vec3(to.x, y, to.z);
            AABB room = getDimensions(getPose()).makeBoundingBox(place);
            if (ground && level.getWorldBorder().isWithinBounds(room) && level.noCollision(this, room) && !level.containsAnyLiquid(room)) {
                return place;
            }
        }
        return null;
    }

    /** Whether the rider's game speaks of the place left behind, not knowing of the step yet. */
    private boolean outdated(Vec3 place) {
        if (tickCount - lastStep >= LATE_NEWS) {
            return false;
        }
        if (place.distanceToSqr(arrived) <= place.distanceToSqr(left)) {
            lastStep = Math.min(lastStep, tickCount - LATE_NEWS); // it knows now
            return false;
        }
        return true;
    }

    @Override
    public void move(MoverType mover, Vec3 by) {
        if (level().isClientSide || mover != MoverType.PLAYER || !outdated(position().add(by))) {
            super.move(mover, by);
        }
    }

    @Override
    public void absMoveTo(double x, double y, double z, float yaw, float pitch) {
        if (level().isClientSide || !outdated(new Vec3(x, y, z))) {
            super.absMoveTo(x, y, z, yaw, pitch);
        }
    }
}
