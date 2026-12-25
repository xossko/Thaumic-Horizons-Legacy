package horizonslegacy.vat;

import horizonslegacy.vat.client.VatClientMessages;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;

/** The effects that only blood alchemy gives (from Thaumic Horizons' EventHandlerEntity). */
final class VatEffects {
    private static final double SHOCK_REACH = 10;
    private static final int SHOCK_CHANCE = 20;
    /** Percent off the price of every primal for each level of vis boost. */
    private static final int BOOST = 5;
    private static final double PULL = 0.1;
    private static final double FASTEST = 0.35;
    /** Sparks each tick behind an item on its way. */
    private static final int TRAIL = 2;
    /** Set by magnets of other mods, and by whatever wants its items left alone. */
    private static final String STAY = "PreventRemoteMovement";

    private VatEffects() {
    }

    /** What an effect does each time its pause is over. */
    private interface Work {
        void on(LivingEntity bearer, int strength);
    }

    private static final class Working extends MobEffect {
        private final IntUnaryOperator pause;
        private final Work work;

        private Working(int colour, IntUnaryOperator pause, Work work) {
            super(MobEffectCategory.BENEFICIAL, colour);
            this.pause = pause;
            this.work = work;
        }

        @Override
        public boolean isDurationEffectTick(int ticks, int strength) {
            return ticks % Math.max(1, pause.applyAsInt(strength)) == 0;
        }

        @Override
        public void applyEffectTick(LivingEntity bearer, int strength) {
            work.on(bearer, strength);
        }
    }

    /** What vis boost takes off every price a wand asks of its bearer. (In Thaumic Horizons nothing read the effect.) */
    static int discount(Player player, Aspect primal) {
        MobEffectInstance boost = player.getEffect(VatContent.VIS_BOOST.get());
        return boost == null ? 0 : BOOST * (boost.getAmplifier() + 1);
    }

    static MobEffect staticShock(int colour) {
        return new Working(colour, strength -> 1, VatEffects::shock);
    }

    static MobEffect visGeneration(int colour) {
        return new Working(colour, strength -> 20 - 3 * strength, VatEffects::generate);
    }

    static MobEffect itemVacuum(int colour) {
        return new Working(colour, strength -> 1, VatEffects::pull);
    }

    static MobEffect photosynthesis(int colour) {
        return new Working(colour, strength -> 15 - 2 * strength, VatEffects::bask);
    }

    /** Sparks jump to those near by, now and then. */
    private static void shock(LivingEntity bearer, int strength) {
        if (bearer.level().isClientSide) {
            return;
        }
        for (LivingEntity near : bearer.level().getEntitiesOfClass(LivingEntity.class, bearer.getBoundingBox().inflate(SHOCK_REACH),
                other -> other != bearer && other.isAlive() && !other.isSpectator())) {
            if (bearer.getRandom().nextInt(1000) < SHOCK_CHANCE * (1 + strength)) {
                DamageSource spark = bearer instanceof Player player ? bearer.damageSources().playerAttack(player) : bearer.damageSources().magic();
                near.hurt(spark, 1f);
                CreatureTraitEvents.arc(bearer, near);
            }
        }
    }

    /** Orbs of the primal aspects come of the bearer. */
    private static void generate(LivingEntity bearer, int strength) {
        if (bearer.level() instanceof ServerLevel level) {
            RandomSource random = bearer.getRandom();
            List<Aspect> primals = Aspects.primals();
            ThaumicLegacyApi.entities().aspectOrb(level, bearer.position(), primals.get(random.nextInt(primals.size())), 1);
        }
    }

    /** Items lying about are drawn to the bearer. */
    private static void pull(LivingEntity bearer, int strength) {
        Level level = bearer.level();
        Vec3 body = bearer.position().add(0, bearer.getBbHeight() / 2, 0);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, bearer.getBoundingBox().inflate(10 + 2 * strength),
                lying -> lying.isAlive() && lying.getClass() == ItemEntity.class && !lying.getPersistentData().getBoolean(STAY))) {
            if (level.isClientSide) {
                for (int i = 0; i < TRAIL; i++) {
                    VatClientMessages.vacuumSpark(level, item.position().offsetRandom(bearer.getRandom(), 0.25f));
                }
                continue;
            }
            Vec3 way = body.subtract(item.position());
            if (way.lengthSqr() < 0.01) {
                continue;
            }
            Vec3 motion = item.getDeltaMovement().add(way.normalize().scale(PULL));
            item.setDeltaMovement(clamp(motion.x), clamp(motion.y), clamp(motion.z));
            item.hasImpulse = true;
        }
    }

    private static double clamp(double speed) {
        return Math.max(-FASTEST, Math.min(FASTEST, speed));
    }

    /** The light of day feeds and heals. */
    private static void bask(LivingEntity bearer, int strength) {
        Level level = bearer.level();
        if (level.isClientSide || !level.isDay() || !level.canSeeSky(bearer.blockPosition())) {
            return;
        }
        bearer.heal(0.5f);
        if (bearer instanceof Player player) {
            player.getFoodData().eat(1, 0.5f);
        }
    }
}
