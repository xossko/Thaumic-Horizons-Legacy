package horizonslegacy.soul;

import horizonslegacy.focus.FocusEffects;
import horizonslegacy.focus.Melting;
import horizonslegacy.vat.Endersteed;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** A steed of fire that carries its rider into the Nether and back (Thaumic Horizons' EntityNightmare). */
public class Nightmare extends Endersteed {
    /** The power of a leap that tears a hole between the worlds. */
    public static final int RIFT_POWER = 90;
    private static final double RISE = 0.1;
    private static final double MOST_RISE = 0.25;
    /** How far above lava its hooves tread. */
    private static final double SOLE = 0.2;

    public Nightmare(EntityType<? extends Nightmare> type, Level level) {
        super(type, level);
        for (BlockPathTypes heat : List.of(BlockPathTypes.LAVA, BlockPathTypes.DAMAGE_FIRE, BlockPathTypes.DANGER_FIRE)) {
            setPathfindingMalus(heat, 0f);
        }
    }

    @Override
    protected void leap(ServerLevel level, int power) {
        if (power < RIFT_POWER || !NightmareTravel.leave(level, this)) {
            super.leap(level, power);
        }
    }

    // ---- lava ----

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return fluid.is(FluidTags.LAVA);
    }

    /** Up through lava, and over it as over firm ground; whether there was lava to tread on. */
    private boolean tread() {
        Vec3 way = getDeltaMovement();
        if (isInLava()) {
            setDeltaMovement(way.x, Math.min(way.y + RISE, MOST_RISE), way.z);
        } else if (way.y <= MOST_RISE && level().getFluidState(BlockPos.containing(getX(), getY() - SOLE, getZ())).is(FluidTags.LAVA)) {
            setDeltaMovement(way.x, 0, way.z);
        } else {
            return false;
        }
        setOnGround(true);
        resetFallDistance();
        return true;
    }

    // ---- fire ----

    @Override
    public void tick() {
        boolean onLava = tread();
        super.tick();
        if (onLava && getDeltaMovement().y <= 0) {
            setOnGround(true); // its move has found no floor
        }
        if (level() instanceof ServerLevel server) {
            scorch(server);
        } else if (walkAnimation.speed() > 0.1f && onGround() && level().getBlockState(getOnPos()).isSolidRender(level(), getOnPos())) {
            FocusEffects.flames(level(), position().add(0, 0.1, 0), 2);
        }
    }

    /** Its hooves burn the grass off the soil; plants, leaves and webs in its way go up in flames. */
    private void scorch(ServerLevel level) {
        if (!isAlive() || !ForgeEventFactory.getMobGriefingEvent(level, this)) {
            return;
        }
        BlockPos under = BlockPos.containing(getX(), getY() - 0.5, getZ());
        if (onGround()) {
            burn(level, under, Melting.DIRT, 10);
        }
        AABB body = horizontalCollision ? getBoundingBox().inflate(0.2, 0, 0.2) : new AABB(position(), position()).expandTowards(0, 1, 0);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(body.minX), Mth.floor(getY()), Mth.floor(body.minZ), Mth.floor(body.maxX), Mth.floor(getY()) + 1,
                Mth.floor(body.maxZ))) {
            burn(level, pos, Melting.AWAY, 15);
        }
    }

    private void burn(ServerLevel level, BlockPos pos, Melting how, int flames) {
        BlockState state = level.getBlockState(pos);
        if (Melting.of(state) != how || getControllingPassenger() instanceof ServerPlayer rider && !level.mayInteract(rider, pos)) {
            return;
        }
        how.apply(level, pos, this);
        FocusEffects.flames(level, Vec3.atCenterOf(pos), flames);
    }

    /** Webs burn before they hold it. */
    @Override
    public void makeStuckInBlock(BlockState state, Vec3 slowness) {
        resetFallDistance();
    }
}
