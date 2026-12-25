package horizonslegacy.planar.plane;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/** What the aspects of a vortex make of a pocket plane: everything about it that no dice decide (Thaumic Horizons' PocketPlaneData). */
public final class PlaneTraits {
    public static final int SMALLEST = 32;
    public static final int LARGEST = 127;

    /** The land's climate, each with a biome of its own (the dimension file names them). */
    public enum Climate implements StringRepresentable {
        TAINTED, EERIE, MAGICAL, DESERT, SAVANNA, JUNGLE, PLAINS, FOREST, SNOWY;

        public static final Codec<Climate> CODEC = StringRepresentable.fromEnum(Climate::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What a layer is made of. */
    public enum Ground {
        PACKED_ICE, WATER, TAINTED_SOIL, WOOL, FLESH, SAND, DIRT, STONE, COBBLESTONE, NETHERRACK, OBSIDIAN, DUST
    }

    /**
     * A layer fills the plane from its floor up to its level, over what the layers before it laid there.
     *
     * @param rough whether its top is hilly
     * @param living whether snow and plants belong on it
     */
    public record Layer(Ground ground, int level, boolean rough, boolean living) {
    }

    private final AspectList aspects;
    private final int total;
    private final int radius;
    private final int noise;
    private final int life;
    private final Climate climate;
    private final List<Layer> layers;

    public PlaneTraits(AspectList aspects) {
        this.aspects = new AspectList(aspects);
        total = this.aspects.total();
        radius = total * 0.75f < LARGEST + 1 ? (int) Math.max(SMALLEST, total * 0.75f) : LARGEST;
        noise = (int) Mth.clamp(50 - 100 * share("ordo") + 100 * share("perditio") + 50 * share("motus") + 100 * share("permutatio")
                + 50 * share("volatus") - 100 * share("iter"), 0, 100);
        life = (int) Mth.clamp(lifeSum(), 0, 100);
        climate = findClimate();
        layers = List.copyOf(findLayers());
    }

    private double lifeSum() {
        return 150 * (share("victus") + share("sano"))
                + 100 * (share("herba") + share("arbor") + share("bestia") - share("mortuus"))
                - 75 * share("venenum")
                + 50 * (share("spiritus") + share("auram") + share("limus") + share("corpus") + share("messis") - share("exanimis"))
                + 25 * (share("lux") + share("tempestas") + share("cognitio") + share("sensus") + share("humanus") + share("meto") + share("pannus")
                - share("tenebrae") - share("telum") - share("fames"));
    }

    private Climate findClimate() {
        if (has("vitium")) {
            return Climate.TAINTED;
        }
        if (has("alienis") || has("exanimis")) {
            return Climate.EERIE;
        }
        if (has("praecantatio") || has("auram")) {
            return Climate.MAGICAL;
        }
        double warmth = Mth.clamp(0.5 + share("ignis") - share("gelum") + 0.5 * (share("lux") + share("motus") + share("potentia")
                - share("aqua") - share("ordo") - share("vacuos")) - 0.25 * (share("tempestas") + share("tenebrae")), 0, 1);
        double moisture = Mth.clamp(0.5 + share("aqua") + 0.5 * (share("tempestas") + share("limus") - share("ignis"))
                - 0.25 * (share("perditio") + share("vacuos")), 0, 1);
        if (warmth > 0.8) {
            return Climate.DESERT;
        }
        if (warmth > 0.5) {
            return moisture < 0.4 ? Climate.SAVANNA : Climate.JUNGLE;
        }
        if (warmth > 0.2) {
            return moisture < 0.4 ? Climate.PLAINS : Climate.FOREST;
        }
        return Climate.SNOWY;
    }

    private List<Layer> findLayers() {
        List<Layer> found = new ArrayList<>();
        int level = PocketPlane.CENTRE_Y;
        if (has("gelum")) {
            found.add(new Layer(Ground.PACKED_ICE, level, false, false));
            level -= depth("gelum", 1);
        }
        if (has("aqua")) {
            found.add(new Layer(Ground.WATER, level, false, true));
            level -= depth("aqua", 1.5);
        }
        if (has("vitium")) {
            found.add(new Layer(Ground.TAINTED_SOIL, level, true, true));
            level -= depth("vitium", 1);
        }
        if (has("pannus")) {
            found.add(new Layer(Ground.WOOL, level, true, false));
            level -= depth("pannus", 1);
        }
        if (has("corpus")) {
            found.add(new Layer(Ground.FLESH, level, true, false));
            level -= depth("corpus", 1);
        }
        if (has("terra")) {
            found.add(new Layer(climate == Climate.DESERT ? Ground.SAND : Ground.DIRT, level, true, true));
            found.add(new Layer(amount("ordo") >= amount("perditio") ? Ground.STONE : Ground.COBBLESTONE, level - 5, true, false));
            level -= depth("terra", 1);
        }
        if (has("ignis")) {
            found.add(new Layer(Ground.NETHERRACK, level, true, false));
            level -= depth("ignis", 1);
        }
        if (has("tutamen")) {
            found.add(new Layer(Ground.OBSIDIAN, level, true, false));
        }
        if (found.isEmpty()) {
            found.add(new Layer(Ground.DUST, level, true, true));
        }
        return found;
    }

    private int depth(String tag, double divisor) {
        return (int) (share(tag) * radius / divisor);
    }

    // ---- questions ----

    public AspectList aspects() {
        return new AspectList(aspects);
    }

    public int amount(String tag) {
        return aspects.get(Aspects.get(tag));
    }

    public boolean has(String tag) {
        return amount(tag) > 0;
    }

    public boolean hasAny(String... tags) {
        for (String tag : tags) {
            if (has(tag)) {
                return true;
            }
        }
        return false;
    }

    /** The aspect's part of the whole, 0 to 1. */
    public double share(String tag) {
        return total == 0 ? 0 : (double) amount(tag) / total;
    }

    public int radius() {
        return radius;
    }

    /** How hilly and torn the land is, 0 to 100. */
    public int noise() {
        return noise;
    }

    /** How much grows and lives there, 0 to 100. */
    public int life() {
        return life;
    }

    public Climate climate() {
        return climate;
    }

    public boolean cold() {
        return climate == Climate.SNOWY;
    }

    public List<Layer> layers() {
        return layers;
    }

    /** The mean of the aspects' colours by their amounts. */
    public int colour() {
        double red = 0;
        double green = 0;
        double blue = 0;
        for (Aspect aspect : aspects.aspects()) {
            double share = share(aspect.tag());
            red += (aspect.colour() >> 16 & 255) * share;
            green += (aspect.colour() >> 8 & 255) * share;
            blue += (aspect.colour() & 255) * share;
        }
        return (int) red << 16 | (int) green << 8 | (int) blue;
    }

    /** How many of the caves a plane of its size could have it does have, 0 to 1. */
    public double hollowness() {
        return Mth.clamp(0.5 - share("vacuos") + 0.5 * (share("fabrico") - share("aer") - share("volatus") - share("vinculum")) + 0.25 * share("ordo"), 0, 1);
    }

    /** What a player in the plane is under the whole time; the book promises it, and Thaumic Horizons chose the effects but gave them to nobody. */
    public List<MobEffect> effects() {
        List<MobEffect> found = new ArrayList<>();
        if (hasAny("motus", "iter")) {
            found.add(MobEffects.MOVEMENT_SPEED);
        }
        if (has("volatus")) {
            found.add(MobEffects.JUMP);
        }
        if (has("sano")) {
            found.add(MobEffects.REGENERATION);
        }
        if (has("instrumentum")) {
            found.add(MobEffects.DIG_SPEED);
        }
        if (has("telum")) {
            found.add(MobEffects.DAMAGE_BOOST);
        }
        if (has("tutamen")) {
            found.add(MobEffects.DAMAGE_RESISTANCE);
        }
        return found;
    }

    /** The shells inside the wall, from the outermost. */
    public List<Ring> rings() {
        List<Ring> found = new ArrayList<>();
        if (has("alienis")) {
            found.add(Ring.ANCIENT_STONE);
        }
        if (has("tenebrae")) {
            found.add(Ring.OBSIDIAN);
        }
        if (has("lux")) {
            found.add(Ring.LIGHT);
        }
        if (has("alienis")) {
            found.add(Ring.ANCIENT_STONE);
        }
        if (has("vitreus")) {
            found.add(Ring.GLASS);
        }
        if (has("gelum")) {
            found.add(Ring.PACKED_ICE);
        }
        if (has("tempestas") || has("aer") && has("aqua")) {
            found.add(Ring.CLOUD);
        }
        return found;
    }

    /** What a shell inside the wall is made of. */
    public enum Ring {
        ANCIENT_STONE, OBSIDIAN, LIGHT, GLASS, PACKED_ICE, CLOUD
    }
}
