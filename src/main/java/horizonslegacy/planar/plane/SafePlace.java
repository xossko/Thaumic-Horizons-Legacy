package horizonslegacy.planar.plane;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Finds where a traveller can stand. The chunks asked about are loaded. */
final class SafePlace {
    private static final int ASIDE = 6;
    private static final int DOWN = 12;
    private static final int UP = 6;

    private SafePlace() {
    }

    /** The nearest place round here with ground under it and room for a player, nothing deadly in it; null when there is none. */
    @Nullable
    static Vec3 near(ServerLevel level, BlockPos wanted) {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(wanted.offset(-ASIDE, -DOWN, -ASIDE), wanted.offset(ASIDE, UP, ASIDE))) {
            double far = pos.distSqr(wanted);
            if (far < nearest && level.getWorldBorder().isWithinBounds(pos) && standable(level, pos)) {
                nearest = far;
                best = pos.immutable();
            }
        }
        return best == null ? null : Vec3.atBottomCenterOf(best);
    }

    private static boolean standable(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) || deadly(level, pos.below())) {
            return false;
        }
        return !deadly(level, pos) && !deadly(level, pos.above()) && level.getFluidState(pos.above()).isEmpty() && room(level, Vec3.atBottomCenterOf(pos));
    }

    private static boolean deadly(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || !level.getFluidState(pos).isEmpty() && !level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                || EntityType.PLAYER.isBlockDangerous(state);
    }

    /** Whether a standing player fits here. */
    static boolean room(ServerLevel level, Vec3 at) {
        AABB body = EntityType.PLAYER.getDimensions().makeBoundingBox(at);
        return level.noCollision(body);
    }

    /** Where a player goes who has no other way: the bed or anchor if it stands, else the world's spawn. */
    static GlobalPos home(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel level = server.getLevel(player.getRespawnDimension());
        BlockPos bed = player.getRespawnPosition();
        if (level != null && bed != null && !PocketPlanes.isPocketPlane(level)
                && Player.findRespawnPositionAndUseSpawnBlock(level, bed, player.getRespawnAngle(), player.isRespawnForced(), true).isPresent()) {
            return GlobalPos.of(level.dimension(), bed);
        }
        return GlobalPos.of(server.overworld().dimension(), server.overworld().getSharedSpawnPos());
    }
}
