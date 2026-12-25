package horizonslegacy.soul;

import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * A nightmare's way between the overworld and the Nether: with a blast behind it, to open space near the same place of the other world
 * (Thaumic Horizons' NightmareTeleporter).
 */
final class NightmareTravel {
    private static final float BLAST = 2f;
    /** How far to each side open space is looked for. */
    private static final int AROUND = 16;
    private static final int HEADROOM = 4;

    private NightmareTravel() {
    }

    /** Takes the steed and who rides it to the other world. False, with nothing done, when there is no way. Server. */
    static boolean leave(ServerLevel level, Nightmare steed) {
        ServerLevel other = other(level);
        if (other == null || !(steed.getControllingPassenger() instanceof ServerPlayer rider)) {
            return false;
        }
        Vec3 place = space(other, steed);
        if (place == null) {
            return false;
        }
        Vec3 behind = steed.position().add(0, steed.getBbHeight() / 2, 0);
        float yaw = rider.getYRot();
        float pitch = rider.getXRot();
        rider.stopRiding();
        rider.teleportTo(other, place.x, place.y, place.z, yaw, pitch);
        if (rider.level() != other) {
            rider.startRiding(steed, true); // something forbade the rider to go
            return false;
        }
        Entity arrived = steed.changeDimension(other, new Arrival(place, steed.getYRot()));
        if (arrived == null) { // something forbade the steed to go: the rider comes back to it
            rider.teleportTo(level, steed.getX(), steed.getY(), steed.getZ(), yaw, pitch);
            rider.startRiding(steed, true);
            return false;
        }
        rider.startRiding(arrived, true);
        rider.resetFallDistance();
        boolean griefs = ForgeEventFactory.getMobGriefingEvent(level, arrived);
        level.explode(null, behind.x, behind.y, behind.z, BLAST, griefs, griefs ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        return true;
    }

    @Nullable
    private static ServerLevel other(ServerLevel level) {
        if (level.dimension() == Level.NETHER) {
            return level.getServer().overworld();
        }
        return level.dimension() == Level.OVERWORLD && level.getServer().isNetherEnabled() ? level.getServer().getLevel(Level.NETHER) : null;
    }

    // ---- open space ----

    /** The closest place that has room for it: near by, farther off, or over the lava near by, on which it walks as on firm ground. */
    @Nullable
    private static Vec3 space(ServerLevel other, Nightmare steed) {
        Vec3 place = closest(other, steed, 0, AROUND, false);
        if (place == null) {
            place = closest(other, steed, AROUND + 1, 2 * AROUND, false);
        }
        return place != null ? place : closest(other, steed, 0, AROUND, true);
    }

    /** The closest place whose column is so many blocks away: three by three blocks of ground if there are any, a narrow place otherwise. */
    @Nullable
    private static Vec3 closest(ServerLevel other, Nightmare steed, int least, int most, boolean lava) {
        BlockPos from = other.getWorldBorder().clampToBounds(steed.getX(), steed.getY(), steed.getZ());
        Vec3 wide = null;
        Vec3 narrow = null;
        double wideWay = Double.MAX_VALUE;
        double narrowWay = Double.MAX_VALUE;
        int top = Math.min(other.getMaxBuildHeight(), other.getMinBuildHeight() + other.getLogicalHeight()) - HEADROOM;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (BlockPos column : BlockPos.betweenClosed(from.offset(-most, 0, -most), from.offset(most, 0, most))) {
            if (Math.max(Math.abs(column.getX() - from.getX()), Math.abs(column.getZ() - from.getZ())) < least || !other.getWorldBorder().isWithinBounds(column)) {
                continue;
            }
            for (int y = top; y > other.getMinBuildHeight(); y--) {
                pos.set(column.getX(), y, column.getZ());
                Vec3 place = Vec3.atBottomCenterOf(pos);
                double way = place.distanceToSqr(steed.position());
                if (way >= wideWay || !stands(other, pos, lava)) {
                    continue;
                }
                if (way < wideWay && wide(other, pos, lava)) {
                    wide = place;
                    wideWay = way;
                } else if (way < narrowWay && wide == null && fits(other, steed, place)) {
                    narrow = place;
                    narrowWay = way;
                }
            }
        }
        return wide != null ? wide : narrow;
    }

    /** Four blocks of air over firm ground, or over lava. */
    private static boolean stands(ServerLevel level, BlockPos pos, boolean lava) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        if (!(lava ? ground.getFluidState().is(FluidTags.LAVA) : ground.isFaceSturdy(level, below, Direction.UP))) {
            return false;
        }
        for (int up = 0; up < HEADROOM; up++) {
            if (!level.isEmptyBlock(pos.above(up))) {
                return false;
            }
        }
        return true;
    }

    private static boolean wide(ServerLevel level, BlockPos pos, boolean lava) {
        for (BlockPos around : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (!stands(level, around, lava)) {
                return false;
            }
        }
        return true;
    }

    private static boolean fits(ServerLevel level, Nightmare steed, Vec3 place) {
        AABB body = steed.getDimensions(steed.getPose()).makeBoundingBox(place);
        return level.noCollision(body) && !level.containsAnyLiquid(body);
    }

    /** Sets it down at the place, without a portal and its sound. */
    private record Arrival(Vec3 place, float yaw) implements ITeleporter {
        @Override
        public PortalInfo getPortalInfo(Entity entity, ServerLevel to, Function<ServerLevel, PortalInfo> usual) {
            return new PortalInfo(place, Vec3.ZERO, yaw, entity.getXRot());
        }

        @Override
        public boolean playTeleportSound(ServerPlayer player, ServerLevel from, ServerLevel to) {
            return false;
        }
    }
}
