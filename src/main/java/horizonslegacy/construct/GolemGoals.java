package horizonslegacy.construct;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** What an animated golem does without a golem core (Thaumic Horizons' EntityAIFollowPlayer and the goals beside it). */
final class GolemGoals {
    private static final double FOLLOWING_PACE = 1.2;

    private GolemGoals() {
    }

    /** Runs from a creeper about to burst. */
    static final class ShunCreeper extends AvoidEntityGoal<Creeper> {
        ShunCreeper(AnimatedGolem golem) {
            super(golem, Creeper.class, creeper -> ((Creeper) creeper).getSwellDir() > 0, 5f, 1.0, FOLLOWING_PACE, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test);
        }
    }

    /** Stays by its owner: close, or 8 blocks off when it is about to explode one day; jumps after one it cannot walk to. */
    static final class FollowOwner extends Goal {
        private static final double NEAR = 2;
        private static final double SAFE = 8;
        private static final double FAR = 12;

        private final AnimatedGolem golem;
        private LivingEntity owner;
        private int untilPath;
        private float waterMalus;

        FollowOwner(AnimatedGolem golem) {
            this.golem = golem;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean apart(LivingEntity from) {
            double distance = golem.explosive() ? SAFE : NEAR;
            return golem.distanceToSqr(from) > distance * distance;
        }

        private boolean held() {
            return golem.isPassenger() || golem.isLeashed();
        }

        @Override
        public boolean canUse() {
            owner = golem.getOwner();
            return owner != null && !owner.isSpectator() && !held() && apart(owner);
        }

        @Override
        public boolean canContinueToUse() {
            return owner.isAlive() && owner.level() == golem.level() && !golem.getNavigation().isDone() && !held() && apart(owner);
        }

        @Override
        public void start() {
            untilPath = 0;
            waterMalus = golem.getPathfindingMalus(BlockPathTypes.WATER);
            golem.setPathfindingMalus(BlockPathTypes.WATER, 0f);
        }

        @Override
        public void stop() {
            owner = null;
            golem.getNavigation().stop();
            golem.setPathfindingMalus(BlockPathTypes.WATER, waterMalus);
        }

        @Override
        public void tick() {
            golem.getLookControl().setLookAt(owner, 10f, golem.getMaxHeadXRot());
            if (--untilPath > 0) {
                return;
            }
            untilPath = adjustedTickDelay(10);
            Path path = golem.getNavigation().createPath(owner, 1);
            if ((path == null || !path.canReach()) && golem.distanceToSqr(owner) >= FAR * FAR) {
                jump();
            } else {
                golem.getNavigation().moveTo(path, FOLLOWING_PACE);
            }
        }

        /** To a free place two blocks from its owner. */
        private void jump() {
            BlockPos at = owner.blockPosition();
            for (int dy : new int[] {0, -1, 1}) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos place = at.offset(dx, dy, dz);
                        if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && WalkNodeEvaluator.getBlockPathTypeStatic(golem.level(), place.mutable()) == BlockPathTypes.WALKABLE
                                && golem.level().noCollision(golem, golem.getBoundingBox().move(place.getX() + 0.5 - golem.getX(), place.getY() - golem.getY(),
                                        place.getZ() + 0.5 - golem.getZ()))) {
                            golem.moveTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, golem.getYRot(), golem.getXRot());
                            golem.getNavigation().stop();
                            return;
                        }
                    }
                }
            }
        }
    }
}
