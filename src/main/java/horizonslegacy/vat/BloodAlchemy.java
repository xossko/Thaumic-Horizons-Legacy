package horizonslegacy.vat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import horizonslegacy.HorizonsLegacy;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;

/**
 * What essentia does to blood. Each aspect leans to several effects; a mixture shows one effect for every two units begun, those it leans
 * to most. (The table of Thaumic Horizons' TileBloodInfuser.)
 */
public final class BloodAlchemy {
    /** Units of essentia in one injection at most. */
    public static final int MOST = 8;
    private static final int TICKS = 100;
    private static final int STEP = 30;

    /** The effects, in the order that settles a tie. */
    enum Sway {
        SPEED("speed"), SLOWNESS("slowness"), HASTE("haste"), FATIGUE("mining_fatigue"), STRENGTH("strength"), HEALING("instant_health"),
        HARM("instant_damage"), LEAPING("jump_boost"), NAUSEA("nausea"), REGENERATION("regeneration"), RESISTANCE("resistance"),
        FIRE_RESISTANCE("fire_resistance"), WATER_BREATHING("water_breathing"), INVISIBILITY("invisibility"), BLINDNESS("blindness"),
        NIGHT_VISION("night_vision"), HUNGER("hunger"), WEAKNESS("weakness"), POISON("poison"), WITHER("wither"), HEALTH_BOOST("health_boost"),
        SATURATION("saturation"), TAINT_POISON(LegacyIds.Effects.TAINT_POISON), FLUX_FLU(LegacyIds.Effects.FLUX_FLU),
        VIS_GENERATION(HorizonsLegacy.id("vis_generation")), ITEM_VACUUM(HorizonsLegacy.id("item_vacuum")), STATIC_SHOCK(HorizonsLegacy.id("static_shock")),
        PHOTOSYNTHESIS(HorizonsLegacy.id("photosynthesis"));

        private final ResourceLocation id;

        Sway(String vanilla) {
            this(new ResourceLocation(vanilla));
        }

        Sway(ResourceLocation id) {
            this.id = id;
        }

        @Nullable
        MobEffect effect() {
            return BuiltInRegistries.MOB_EFFECT.get(id);
        }
    }

    private static final Map<String, Map<Sway, Integer>> TABLE = new HashMap<>();

    static {
        lean("aer", Sway.SPEED, 3, Sway.LEAPING, 4, Sway.WATER_BREATHING, 3);
        lean("terra", Sway.SLOWNESS, 3, Sway.HASTE, 4, Sway.STRENGTH, 1, Sway.RESISTANCE, 2);
        lean("ignis", Sway.SPEED, 1, Sway.STRENGTH, 2, Sway.FIRE_RESISTANCE, 6, Sway.NIGHT_VISION, 1);
        lean("aqua", Sway.SPEED, 2, Sway.HASTE, 2, Sway.REGENERATION, 1, Sway.FIRE_RESISTANCE, 2, Sway.WATER_BREATHING, 3);
        lean("ordo", Sway.SLOWNESS, 2, Sway.FATIGUE, 3, Sway.RESISTANCE, 3, Sway.HEALTH_BOOST, 2);
        lean("perditio", Sway.HARM, 1, Sway.NAUSEA, 1, Sway.HUNGER, 1, Sway.WEAKNESS, 2, Sway.POISON, 2, Sway.WITHER, 3);
        lean("vacuos", Sway.INVISIBILITY, 4, Sway.HUNGER, 2, Sway.ITEM_VACUUM, 4);
        lean("lux", Sway.BLINDNESS, 2, Sway.NIGHT_VISION, 8);
        lean("tempestas", Sway.SPEED, 1, Sway.LEAPING, 2, Sway.BLINDNESS, 1, Sway.STATIC_SHOCK, 8);
        lean("motus", Sway.SPEED, 5, Sway.LEAPING, 5);
        lean("gelum", Sway.SLOWNESS, 2, Sway.FATIGUE, 2, Sway.RESISTANCE, 2, Sway.INVISIBILITY, 2, Sway.WEAKNESS, 2);
        lean("vitreus", Sway.FATIGUE, 2, Sway.STRENGTH, 2, Sway.INVISIBILITY, 6);
        lean("victus", Sway.HEALING, 2, Sway.REGENERATION, 6, Sway.HEALTH_BOOST, 2);
        lean("venenum", Sway.FATIGUE, 1, Sway.NAUSEA, 1, Sway.HUNGER, 1, Sway.POISON, 6, Sway.WEAKNESS, 1);
        lean("potentia", Sway.SPEED, 2, Sway.HASTE, 2, Sway.STRENGTH, 1, Sway.LEAPING, 1, Sway.VIS_GENERATION, 1, Sway.STATIC_SHOCK, 3);
        lean("permutatio", Sway.SPEED, 2, Sway.HASTE, 2, Sway.LEAPING, 1, Sway.WEAKNESS, 2, Sway.ITEM_VACUUM, 3);
        lean("metallum", Sway.SLOWNESS, 2, Sway.HASTE, 2, Sway.STRENGTH, 2, Sway.RESISTANCE, 4);
        lean("mortuus", Sway.HARM, 6, Sway.NAUSEA, 1, Sway.HUNGER, 1, Sway.WEAKNESS, 1, Sway.WITHER, 1);
        lean("volatus", Sway.SPEED, 2, Sway.LEAPING, 8);
        lean("tenebrae", Sway.INVISIBILITY, 4, Sway.BLINDNESS, 5, Sway.NIGHT_VISION, 1);
        lean("spiritus", Sway.HEALING, 2, Sway.REGENERATION, 1, Sway.INVISIBILITY, 3, Sway.NIGHT_VISION, 2, Sway.HEALTH_BOOST, 1, Sway.VIS_GENERATION, 1);
        lean("sano", Sway.HEALING, 6, Sway.REGENERATION, 2, Sway.HEALTH_BOOST, 2);
        lean("iter", Sway.SPEED, 8, Sway.LEAPING, 2);
        lean("alienis", Sway.INVISIBILITY, 2, Sway.BLINDNESS, 2, Sway.NIGHT_VISION, 2, Sway.FLUX_FLU, 2, Sway.VIS_GENERATION, 2);
        lean("praecantatio", Sway.FLUX_FLU, 5, Sway.VIS_GENERATION, 5);
        lean("auram", Sway.VIS_GENERATION, 10);
        lean("vitium", Sway.FLUX_FLU, 2, Sway.WITHER, 2, Sway.TAINT_POISON, 6);
        lean("limus", Sway.SLOWNESS, 4, Sway.FATIGUE, 2, Sway.NAUSEA, 2, Sway.POISON, 2);
        lean("herba", Sway.SATURATION, 2, Sway.PHOTOSYNTHESIS, 8);
        lean("arbor", Sway.SLOWNESS, 2, Sway.RESISTANCE, 2, Sway.PHOTOSYNTHESIS, 6);
        lean("bestia", Sway.SPEED, 1, Sway.STRENGTH, 5, Sway.REGENERATION, 1, Sway.WATER_BREATHING, 1, Sway.NIGHT_VISION, 1, Sway.HEALTH_BOOST, 1);
        lean("corpus", Sway.REGENERATION, 2, Sway.HEALTH_BOOST, 2, Sway.SATURATION, 6);
        lean("exanimis", Sway.HUNGER, 2, Sway.WITHER, 2, Sway.HARM, 6);
        lean("cognitio", Sway.NIGHT_VISION, 2, Sway.FLUX_FLU, 3, Sway.VIS_GENERATION, 3, Sway.ITEM_VACUUM, 2);
        lean("sensus", Sway.INVISIBILITY, 4, Sway.NIGHT_VISION, 6);
        lean("humanus", Sway.HEALING, 3, Sway.REGENERATION, 3, Sway.HEALTH_BOOST, 4);
        lean("messis", Sway.SATURATION, 6, Sway.PHOTOSYNTHESIS, 4);
        lean("perfodio", Sway.HASTE, 10);
        lean("instrumentum", Sway.SPEED, 1, Sway.HASTE, 8, Sway.RESISTANCE, 1);
        lean("meto", Sway.HASTE, 2, Sway.HEALING, 1, Sway.SATURATION, 5, Sway.PHOTOSYNTHESIS, 2);
        lean("telum", Sway.HASTE, 2, Sway.STRENGTH, 8);
        lean("tutamen", Sway.RESISTANCE, 8, Sway.FIRE_RESISTANCE, 2);
        lean("fames", Sway.WEAKNESS, 1, Sway.SATURATION, 8, Sway.ITEM_VACUUM, 1);
        lean("lucrum", Sway.SATURATION, 2, Sway.ITEM_VACUUM, 8);
        lean("fabrico", Sway.FATIGUE, 2, Sway.HEALING, 2, Sway.RESISTANCE, 2, Sway.HEALTH_BOOST, 4);
        lean("pannus", Sway.FATIGUE, 2, Sway.RESISTANCE, 4, Sway.BLINDNESS, 2, Sway.WEAKNESS, 2);
        lean("machina", Sway.SPEED, 2, Sway.HASTE, 4, Sway.STRENGTH, 4);
        lean("vinculum", Sway.SLOWNESS, 8, Sway.FATIGUE, 2);
    }

    private BloodAlchemy() {
    }

    private static void lean(String aspect, Object... sways) {
        Map<Sway, Integer> weights = new EnumMap<>(Sway.class);
        for (int i = 0; i < sways.length; i += 2) {
            weights.put((Sway) sways[i], (Integer) sways[i + 1]);
        }
        TABLE.put(aspect, weights);
    }

    /** An effect and how much something leans to it. */
    public record Lean(MobEffect effect, int weight) {
    }

    /** The aspects that do anything to blood, by their tags. */
    static List<String> aspects() {
        return List.copyOf(TABLE.keySet());
    }

    /** What an aspect leans to, the strongest first. */
    public static List<Lean> of(Aspect aspect) {
        return sorted(TABLE.getOrDefault(aspect.tag(), Map.of()));
    }

    private static List<Lean> sorted(Map<Sway, Integer> weights) {
        List<Lean> found = new ArrayList<>();
        Arrays.stream(Sway.values()).filter(sway -> weights.getOrDefault(sway, 0) > 0)
                .sorted((one, other) -> weights.get(other) - weights.get(one)).forEach(sway -> {
                    MobEffect effect = sway.effect();
                    if (effect != null) {
                        found.add(new Lean(effect, weights.get(sway)));
                    }
                });
        return found;
    }

    /** The effects blood gets from this essentia. */
    public static List<MobEffectInstance> effects(AspectList essentia) {
        Map<Sway, Integer> sum = new EnumMap<>(Sway.class);
        int units = 0;
        for (Aspect aspect : essentia.aspects()) {
            int amount = essentia.get(aspect);
            Map<Sway, Integer> weights = TABLE.get(aspect.tag());
            if (weights != null) {
                weights.forEach((sway, weight) -> sum.merge(sway, weight * amount, Integer::sum));
                units += amount;
            }
        }
        List<MobEffectInstance> effects = new ArrayList<>();
        for (Lean lean : sorted(sum)) {
            if (effects.size() < (units + 1) / 2) {
                int ticks = lean.effect().isInstantenous() ? 1 : TICKS * lean.weight();
                effects.add(new MobEffectInstance(lean.effect(), ticks, lean.weight() / STEP));
            }
        }
        return effects;
    }

    /** The colour blood takes on from this essentia: the mean of the aspects'. */
    public static int colour(AspectList essentia) {
        int red = 0;
        int green = 0;
        int blue = 0;
        int units = Math.max(1, essentia.total());
        for (Aspect aspect : essentia.aspects()) {
            int amount = essentia.get(aspect);
            red += (aspect.colour() >> 16 & 255) * amount;
            green += (aspect.colour() >> 8 & 255) * amount;
            blue += (aspect.colour() & 255) * amount;
        }
        return red / units << 16 | green / units << 8 | blue / units;
    }
}
