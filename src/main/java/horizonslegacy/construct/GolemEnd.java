package horizonslegacy.construct;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;

/** What becomes of an animated block when its golem is no more: an explosion, or the block again. */
final class GolemEnd {
    private static final float BLAST_OF_TNT = 4f;
    private static final float BLAST = 3f;
    /** An empty place where nobody stands; an empty place; also one with grass, water or snow. */
    private static final int FREE = 2;
    private static final int EMPTY = 1;
    private static final int REPLACEABLE = 0;

    private GolemEnd() {
    }

    /** Once for each golem, which its caller takes out of the world. Server. */
    static void of(ServerLevel level, Entity golem, BlockState body, boolean explosive) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(LegacyIds.Sounds.CRAFTFAIL);
        level.playSound(null, golem.getX(), golem.getY(), golem.getZ(), sound == null ? SoundEvents.EMPTY : sound, SoundSource.NEUTRAL, 1f, 1f);
        if (bursts(body, explosive)) {
            float blast = GolemKind.of(body) == GolemKind.TNT ? BLAST_OF_TNT : BLAST;
            level.explode(golem, golem.getX(), golem.getY(), golem.getZ(), blast, Level.ExplosionInteraction.TNT);
        } else if (!body.isAir()) {
            putBack(level, golem, body);
        }
    }

    static boolean bursts(BlockState body, boolean explosive) {
        return explosive || GolemKind.of(body) == GolemKind.TNT;
    }

    /** Sets the block where the golem stood, else in the nearest free place round it, else drops what digging it whole gives. */
    private static void putBack(ServerLevel level, Entity golem, BlockState body) {
        BlockPos centre = BlockPos.containing(golem.getX(), golem.getY() + 0.5, golem.getZ());
        for (int place = FREE; place >= REPLACEABLE; place--) {
            if (putAt(level, golem, centre, body, place)) {
                return;
            }
            for (int dy : new int[] {0, -1, 1}) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (putAt(level, golem, centre.offset(dx, dy, dz), body, place)) {
                            return;
                        }
                    }
                }
            }
        }
        WholeBlock.of(level, centre, body, null).forEach(drop -> Block.popResource(level, centre, drop));
    }

    private static boolean putAt(ServerLevel level, Entity golem, BlockPos pos, BlockState body, int place) {
        if (!level.isLoaded(pos) || !level.isInWorldBounds(pos)) {
            return false;
        }
        BlockState there = level.getBlockState(pos);
        boolean fits = there.isAir() || place == REPLACEABLE && there.canBeReplaced() && !there.hasBlockEntity();
        if (!fits || !body.canSurvive(level, pos) || place == FREE && taken(level, golem, pos, body)
                || ForgeEventFactory.onBlockPlace(golem, BlockSnapshot.create(level.dimension(), level, pos), Direction.UP)) {
            return false;
        }
        BlockState fitted = Block.updateFromNeighbourShapes(body, level, pos);
        if (!level.setBlock(pos, fitted.isAir() ? body : fitted, Block.UPDATE_ALL)) {
            return false;
        }
        BlockCrumbs.show(level, pos, body);
        return true;
    }

    /** Whether somebody else than the golem stands there. */
    private static boolean taken(ServerLevel level, Entity golem, BlockPos pos, BlockState body) {
        return !level.isUnobstructed(golem, body.getCollisionShape(level, pos, CollisionContext.empty()).move(pos.getX(), pos.getY(), pos.getZ()));
    }
}
