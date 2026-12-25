package horizonslegacy.vat;

import horizonslegacy.HorizonsLegacy;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.OcelotAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;

/** A cat whose gaze burns the undead round it; it does not bite them (Thaumic Horizons' EntityGravekeeper). */
public class Gravekeeper extends InfusedCat {
    /** What it hunts beside the undead monsters. */
    public static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, HorizonsLegacy.id("gravekeeper_prey"));
    private static final double REACH = 5;
    private static final float DAMAGE = 2;
    private static final int BEAM_COLOUR = 0xFFF144;
    /** A beam is shown for some ticks, so it is renewed only now and then. */
    private static final int BEAM_TIME = 3;
    private static final int RIBBONS = 4;
    private static final double SPREAD = 0.2;

    public Gravekeeper(EntityType<? extends Gravekeeper> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof OcelotAttackGoal);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false,
                prey -> prey instanceof Enemy && prey.getMobType() == MobType.UNDEAD || prey.getType().is(PREY)));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return target instanceof LivingEntity living && living.getMobType() == MobType.UNDEAD || target.hurt(damageSources().mobAttack(this), DAMAGE);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        for (LivingEntity near : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(REACH), Gravekeeper::burns)) {
            near.setSecondsOnFire(1);
            if (tickCount % BEAM_TIME == 0) {
                beam(near);
            }
        }
    }

    /** One ribbon alone is faint: several, which spread toward the creature, shine by night and are seen by day. */
    private void beam(LivingEntity burning) {
        // beams are told apart by where they start
        Vec3 start = getBoundingBox().getCenter().add((burning.getId() % 7 - 3) * 0.01, (burning.getId() % 5 - 2) * 0.01, (burning.getId() % 3 - 1) * 0.01);
        Vec3 end = burning.getBoundingBox().getCenter();
        Vec3 aside = end.subtract(start).cross(new Vec3(0, SPREAD, 0)).normalize().scale(SPREAD);
        for (int i = 0; i < RIBBONS; i++) {
            float turn = Mth.TWO_PI * (i + 0.5f) / RIBBONS;
            ThaumicLegacyApi.effects().beam(level(), start.add(0, 0.002 * i, 0), end.add(aside.scale(Mth.cos(turn))).add(0, SPREAD * Mth.sin(turn), 0),
                    BEAM_COLOUR, 0);
        }
    }

    /** Every undead creature but those that belong to somebody. */
    private static boolean burns(LivingEntity creature) {
        return creature.getMobType() == MobType.UNDEAD && creature.isAlive() && !(creature instanceof OwnableEntity owned && owned.getOwnerUUID() != null);
    }
}
