package horizonslegacy.vat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;

/**
 * Walks to taint, or to grass of tainted land, and eats it (Thaumic Horizons' EntityAIEatTaint). It claims neither the legs nor the
 * eyes, so a pig that strolls or looks about finds its meal all the same.
 */
final class EatTaintGoal extends Goal {
    private static final double BITE = 4;
    private static final int PATIENCE = 500;
    private static final int GUESSES = 30;
    private static final int REST_AFTER_TAINT = 20;
    private static final int REST_AFTER_GRASS = 10;
    /** What it could not get to it leaves alone for a while: behind a fence it would else stand before it for ever. */
    static final int REST_AFTER_NOTHING = 100;
    private final Taintfeeder pig;
    @Nullable
    private BlockPos meal;
    private long hungryAt;
    private int ticksLeft;

    EatTaintGoal(Taintfeeder pig) {
        this.pig = pig;
    }

    @Override
    public boolean canUse() {
        if (pig.level().getGameTime() < hungryAt || !ForgeEventFactory.getMobGriefingEvent(pig.level(), pig)) {
            return false;
        }
        meal = find();
        return meal != null;
    }

    /** The first meal within two blocks, else one of a few places looked at farther off, where taint must lie open to the air. */
    @Nullable
    private BlockPos find() {
        BlockPos here = pig.blockPosition();
        for (BlockPos near : BlockPos.betweenClosed(here.offset(-2, -2, -2), here.offset(2, 2, 2))) {
            if (taint(near) || taintedGrass(near)) {
                return near.immutable();
            }
        }
        RandomSource random = pig.getRandom();
        for (int i = 0; i < GUESSES; i++) {
            BlockPos far = here.offset(random.nextInt(17) - 8, random.nextInt(5) - 2, random.nextInt(17) - 8);
            if (taint(far) && pig.level().isEmptyBlock(far.above()) || taintedGrass(far)) {
                return far;
            }
        }
        return null;
    }

    private boolean taint(BlockPos pos) {
        if (!pig.level().isLoaded(pos)) {
            return false;
        }
        BlockState state = pig.level().getBlockState(pos);
        return state.is(LegacyIds.BlockTags.TAINT_MATERIAL) && state.getDestroySpeed(pig.level(), pos) >= 0;
    }

    private boolean taintedGrass(BlockPos pos) {
        return pig.level().isLoaded(pos) && pig.level().getBlockState(pos).is(Blocks.GRASS_BLOCK) && CreatureNeeds.inTaintedLand(pig.level(), pos);
    }

    @Override
    public void start() {
        ticksLeft = adjustedTickDelay(PATIENCE);
        pig.getNavigation().moveTo(meal.getX() + 0.5, meal.getY() + 0.5, meal.getZ() + 0.5, 1);
        tick();
    }

    @Override
    public boolean canContinueToUse() {
        return meal != null && ticksLeft > 0 && !pig.getNavigation().isDone();
    }

    @Override
    public void tick() {
        ticksLeft--;
        if (meal == null) {
            return;
        }
        Vec3 at = Vec3.atCenterOf(meal);
        pig.getLookControl().setLookAt(at.x, at.y, at.z, 30f, 30f);
        if (pig.distanceToSqr(at) <= BITE && pig.level() instanceof ServerLevel level) {
            if (taint(meal)) {
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, meal, Block.getId(level.getBlockState(meal)));
                level.removeBlock(meal, false);
                eaten(level, REST_AFTER_TAINT);
            } else if (taintedGrass(meal)) {
                level.setBlockAndUpdate(meal, Blocks.DIRT.defaultBlockState());
                eaten(level, REST_AFTER_GRASS);
            }
            meal = null;
        }
    }

    private void eaten(ServerLevel level, int rest) {
        CreatureNeeds.cleanse(level, meal);
        level.playSound(null, pig, SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.2f,
                ((pig.getRandom().nextFloat() - pig.getRandom().nextFloat()) * 0.7f + 1f) * 2f);
        pig.heal(1);
        hungryAt = level.getGameTime() + rest;
    }

    @Override
    public void stop() {
        if (meal != null) {
            hungryAt = pig.level().getGameTime() + REST_AFTER_NOTHING;
        }
        meal = null;
        pig.getNavigation().stop();
    }
}
