package horizonslegacy.vat;

import horizonslegacy.HorizonsLegacy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;

/** How an idle vat heals, cures and feeds whoever is in it, and what it asks for to do so. (The idle work of Thaumic Horizons' TileVat.) */
final class VatCare {
    /** Harmful effects the vat has no cure for. */
    static final TagKey<MobEffect> INCURABLE = TagKey.create(Registries.MOB_EFFECT, HorizonsLegacy.id("incurable_in_vat"));
    private static final float STRONG_HEAL = 8f;
    private static final float WEAK_HEAL = 4f;
    private static final int STRONG_PAUSE = 40;
    private static final int WEAK_PAUSE = 50;

    private VatCare() {
    }

    static void tend(VatBlockEntity vat, LivingEntity patient) {
        boolean undead = patient.getMobType() == MobType.UNDEAD;
        Aspect strong = Aspects.get(undead ? "exanimis" : "sano");
        Aspect weak = Aspects.get(undead ? "mortuus" : "victus");
        heal(vat, patient, strong, STRONG_HEAL, STRONG_PAUSE);
        heal(vat, patient, weak, WEAK_HEAL, WEAK_PAUSE);
        List<MobEffect> ills = ills(patient);
        if (!ills.isEmpty()) {
            if (vat.use(strong, WEAK_PAUSE)) {
                ills.forEach(patient::removeEffect);
            } else {
                vat.demanded().raise(strong, 1);
            }
        }
        if (patient instanceof Player player && player.getFoodData().needsFood()) {
            Aspect food = Aspects.get("fames");
            if (vat.use(food, WEAK_PAUSE)) {
                player.getFoodData().eat(4, 2f);
            }
            if (player.getFoodData().needsFood()) {
                vat.demanded().raise(food, 1);
            }
        }
    }

    private static void heal(VatBlockEntity vat, LivingEntity patient, Aspect with, float amount, int pause) {
        if (patient.getHealth() >= patient.getMaxHealth()) {
            return;
        }
        if (vat.use(with, pause)) {
            patient.heal(amount);
        }
        if (patient.getHealth() < patient.getMaxHealth()) {
            vat.demanded().raise(with, 1);
        }
    }

    private static List<MobEffect> ills(LivingEntity patient) {
        List<MobEffect> found = new ArrayList<>();
        for (MobEffectInstance effect : patient.getActiveEffects()) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL && !BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.getEffect()).is(INCURABLE)) {
                found.add(effect.getEffect());
            }
        }
        return found;
    }
}
