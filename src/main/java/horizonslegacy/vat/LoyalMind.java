package horizonslegacy.vat;

import horizonslegacy.recipe.CreatureTrait;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * The mind of a creature infused with loyalty: it forgets everything it did before, follows its owner, waits where it is told to, and fights
 * whoever hurts its owner or is hurt by them. (Thaumic Horizons' applyNewAI and its EntityAI classes.)
 */
final class LoyalMind {
    /** What a bite of a creature does before its own strength is added. */
    private static final float BITE = 3f;

    private LoyalMind() {
    }

    static void instilIfLoyal(LivingEntity creature) {
        if (CreatureInfusions.has(creature, CreatureTrait.INSTILLED_LOYALTY)) {
            instil(creature);
        }
    }

    static void instil(LivingEntity creature) {
        if (!(creature instanceof PathfinderMob mob) || creature.level().isClientSide) {
            return;
        }
        for (GoalSelector mind : List.of(mob.goalSelector, mob.targetSelector)) {
            // one that is taken out while it runs would hold the legs it moves for ever
            mind.getRunningGoals().forEach(WrappedGoal::stop);
            mind.removeAllGoals(goal -> true);
        }
        mob.getBrain().removeAllBehaviors();
        mob.setTarget(null);
        mob.goalSelector.addGoal(1, new FloatGoal(mob));
        mob.goalSelector.addGoal(2, new Wait(mob));
        mob.goalSelector.addGoal(3, new LeapAtTargetGoal(mob, 0.4f));
        mob.goalSelector.addGoal(4, new Bite(mob));
        mob.goalSelector.addGoal(5, new Follow(mob));
        if (mob instanceof Animal animal) {
            mob.goalSelector.addGoal(6, new BreedGoal(animal, 1.0));
        }
        mob.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(mob, 1.0));
        mob.goalSelector.addGoal(9, new LookAtPlayerGoal(mob, Player.class, 8f));
        mob.goalSelector.addGoal(9, new RandomLookAroundGoal(mob));
        mob.targetSelector.addGoal(1, new Defend(mob, true));
        mob.targetSelector.addGoal(2, new Defend(mob, false));
        mob.targetSelector.addGoal(3, new Resent(mob));
    }

    /** Whom it follows, when they are in the same level and alive. */
    @Nullable
    static Player owner(Mob mob) {
        CreatureInfusions infusions = CreatureInfusions.of(mob);
        UUID owner = infusions == null ? null : infusions.owner();
        Player player = owner == null ? null : mob.level().getPlayerByUUID(owner);
        return player != null && player.isAlive() && !player.isSpectator() ? player : null;
    }

    static boolean isWaiting(Mob mob) {
        CreatureInfusions infusions = CreatureInfusions.of(mob);
        return infusions != null && infusions.isWaiting();
    }

    /** Never at its owner, nor at another creature of theirs. */
    static boolean mayFight(Mob mob, @Nullable LivingEntity target) {
        CreatureInfusions own = CreatureInfusions.of(mob);
        if (target == null || own == null || own.owner() == null) {
            return target != null;
        }
        if (target.getUUID().equals(own.owner())) {
            return false;
        }
        if (target instanceof net.minecraft.world.entity.OwnableEntity pet && own.owner().equals(pet.getOwnerUUID())) {
            return false;
        }
        CreatureInfusions other = CreatureInfusions.of(target);
        return other == null || !own.owner().equals(other.owner());
    }

    /** Stays where it was told to; without its owner about it only stays if it was told. */
    private static final class Wait extends Goal {
        private final PathfinderMob mob;

        private Wait(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isWaiting(mob) && !mob.isInWaterOrBubble() && mob.onGround();
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
    }

    /** Bites with its own strength on top of what any beast can do, so that a cow or a sheep can defend its owner too. */
    private static final class Bite extends MeleeAttackGoal {
        private Bite(PathfinderMob mob) {
            super(mob, 1.0, true);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distance) {
            if (distance <= getAttackReachSqr(target) && isTimeToAttack()) {
                resetAttackCooldown();
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                if (target.hurt(mob.damageSources().mobAttack(mob), strength(mob))) {
                    mob.setLastHurtMob(target);
                }
            }
        }
    }

    static float strength(LivingEntity mob) {
        AttributeInstance own = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (own != null) {
            return BITE + (float) own.getValue();
        }
        // a creature with no strength of its own still gains from claws and fangs
        CreatureInfusions infusions = CreatureInfusions.of(mob);
        double share = 1;
        if (infusions != null) {
            for (CreatureTrait trait : infusions.traits()) {
                share += trait.attribute() == Attributes.ATTACK_DAMAGE ? trait.attributeBonus() : 0;
            }
        }
        return (float) (BITE * share);
    }

    /** Comes after its owner from ten blocks away, and to their side at once when it cannot walk there. */
    private static final class Follow extends Goal {
        private static final double START = 10;
        private static final double STOP = 2;
        private static final double LEFT_BEHIND = 12;

        private final PathfinderMob mob;
        @Nullable
        private Player owner;
        private int next;

        private Follow(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            owner = isWaiting(mob) ? null : owner(mob);
            return owner != null && mob.distanceToSqr(owner) >= START * START;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && owner.level() == mob.level() && !isWaiting(mob) && !mob.getNavigation().isDone()
                    && mob.distanceToSqr(owner) > STOP * STOP;
        }

        @Override
        public void start() {
            next = 0;
        }

        @Override
        public void stop() {
            owner = null;
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(owner, 10f, mob.getMaxHeadXRot());
            if (--next > 0) {
                return;
            }
            next = adjustedTickDelay(10);
            if (!mob.getNavigation().moveTo(owner, 1.0) && !mob.isLeashed() && !mob.isPassenger() && mob.distanceToSqr(owner) >= LEFT_BEHIND * LEFT_BEHIND) {
                comeAtOnce(mob, owner);
            }
        }

        private static void comeAtOnce(PathfinderMob mob, Player owner) {
            BlockPos middle = owner.blockPosition();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos at = middle.offset(x, 0, z);
                    if ((Math.abs(x) == 2 || Math.abs(z) == 2) && mob.level().isLoaded(at)
                            && WalkNodeEvaluator.getBlockPathTypeStatic(mob.level(), at.mutable()) == BlockPathTypes.WALKABLE
                            && mob.level().noCollision(mob, mob.getBoundingBox().move(at.getX() + 0.5 - mob.getX(), at.getY() - mob.getY(), at.getZ() + 0.5 - mob.getZ()))) {
                        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, mob.getYRot(), mob.getXRot());
                        mob.getNavigation().stop();
                        return;
                    }
                }
            }
        }
    }

    /** Turns on whoever hurt its owner, or on whomever its owner struck. */
    private static final class Defend extends TargetGoal {
        private final boolean attacker;
        @Nullable
        private LivingEntity found;
        private int answered;

        private Defend(PathfinderMob mob, boolean attacker) {
            super(mob, false);
            this.attacker = attacker;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        private int time(Player owner) {
            return attacker ? owner.getLastHurtByMobTimestamp() : owner.getLastHurtMobTimestamp();
        }

        @Override
        public boolean canUse() {
            Player owner = isWaiting(mob) ? null : owner(mob);
            if (owner == null) {
                return false;
            }
            found = attacker ? owner.getLastHurtByMob() : owner.getLastHurtMob();
            return time(owner) != answered && mayFight(mob, found) && canAttack(found, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            mob.setTarget(found);
            Player owner = owner(mob);
            if (owner != null) {
                answered = time(owner);
            }
            super.start();
        }
    }

    /** Turns on whoever hurt it, and calls others of its kind. */
    private static final class Resent extends HurtByTargetGoal {
        private Resent(PathfinderMob mob) {
            super(mob);
            setAlertOthers();
        }

        @Override
        public boolean canUse() {
            return mayFight(mob, mob.getLastHurtByMob()) && super.canUse();
        }
    }
}
