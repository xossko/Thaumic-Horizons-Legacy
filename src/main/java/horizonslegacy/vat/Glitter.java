package horizonslegacy.vat;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.EffectService;

/** Sparkles that hang in the air round a creature. */
final class Glitter {
    private static final float SIZE = 2;
    private static final int LIFE = 18;

    private Glitter() {
    }

    /** Call it each tick; only a player's game shows anything. The colour is one of Thaumcraft's kinds of sparkles. */
    static void round(LivingEntity creature, float chance, int kind) {
        RandomSource random = creature.getRandom();
        if (!creature.level().isClientSide || creature.isInvisible() || random.nextFloat() >= chance) {
            return;
        }
        float angle = random.nextFloat() * Mth.TWO_PI;
        Vec3 at = creature.position().add(creature.getBbWidth() * Mth.cos(angle), creature.getBbHeight() * (random.nextFloat() - 0.1f) * 1.2f,
                creature.getBbWidth() * Mth.sin(angle));
        EffectService effects = ThaumicLegacyApi.effects();
        effects.sparkle(creature.level(), at, effects.colourOfType(kind, false, random), SIZE, LIFE, 0f);
    }
}
