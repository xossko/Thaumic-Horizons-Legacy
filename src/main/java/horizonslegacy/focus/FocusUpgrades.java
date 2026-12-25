package horizonslegacy.focus;

import horizonslegacy.HorizonsLegacy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.FocusBase;
import thaumiclegacy.api.wand.FocusUpgrade;

/** The upgrades only these foci take, each at the ranks the original offered it. */
public final class FocusUpgrades {
    /** Containment: what is held moves slowly, slower with the second rank. */
    public static final FocusUpgrade SLOW = register("slow", ContainmentFocus.class, Set.of(2, 4), "vinculum");
    /** Liquefaction: ore leaves nuggets beside its ingot. */
    public static final FocusUpgrade NUGGETS = register("nuggets", LiquefactionFocus.class, Set.of(1, 2, 4), "metallum");
    /** Liquefaction: ore melts as its native cluster would. */
    public static final FocusUpgrade PURITY = register("purity", LiquefactionFocus.class, Set.of(5), "ordo");
    /** Disintegration: weakens creatures and slows them. */
    public static final FocusUpgrade ENERVATION = register("enervation", DisintegrationFocus.class, Set.of(5), "mortuus");
    /** Animation: the golem attacks everything but its owner. */
    public static final FocusUpgrade BERSERK = register("berserk", AnimationFocus.class, Set.of(3), "telum");
    /** Animation: the golem ends in an explosion. */
    public static final FocusUpgrade DETONATION = register("detonation", AnimationFocus.class, Set.of(5), "telum");
    /** Illumination: the orb burns the undead. */
    public static final FocusUpgrade SOLAR = register("solar", IlluminationFocus.class, Set.of(3), "ordo", "vacuos");

    private FocusUpgrades() {
    }

    /** Loads the class, and with it the upgrades: from the mod's constructor. */
    static void register() {
    }

    private static FocusUpgrade register(String name, Class<? extends FocusBase> focus, Set<Integer> ranks, String... components) {
        List<Aspect> aspects = new ArrayList<>();
        for (String component : components) {
            aspects.add(Aspects.get(component));
        }
        return FocusUpgrade.register(HorizonsLegacy.id(name), HorizonsLegacy.id("textures/foci/" + name + ".png"), ranks.size(), aspects, null,
                stack -> focus.isInstance(stack.getItem()) && ranks.contains(FocusBase.upgrades(stack).size() + 1));
    }

    /** Ranks of an upgrade in the focus of a wand's cast. */
    static int rank(ItemStack focus, FocusUpgrade upgrade) {
        return FocusBase.rank(focus, upgrade);
    }
}
