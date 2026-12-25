package horizonslegacy.core;

import com.google.gson.JsonPrimitive;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import horizonslegacy.HorizonsLegacy;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import thaumiclegacy.api.research.ConditionWords;

/**
 * horizonslegacy-common.toml: the options of the game's rules, a section per area. In multiplayer the server's count: it
 * sends the ones a client shows ({@link SyncOptions}). Recipes ask for an option with the condition horizonslegacy:config
 * ({@link ConfigCondition}), research with the words registered here.
 *
 * <p>Thaumic Horizons' options that 1.20.1 has no use for are gone: the pocket dimension's number and the five potion numbers.
 */
public final class HorizonsConfig {
    public static final ForgeConfigSpec SPEC;

    /** Points of warp a warped tumor holds. */
    public static final ForgeConfigSpec.IntValue WARPED_TUMOR_WARP;
    /** Whether a vortex can be opened into a pocket plane, with everything that comes of one. */
    public static final ForgeConfigSpec.BooleanValue POCKET_PLANES;
    /** Whether the golemancer's bell has its second recipe. */
    public static final ForgeConfigSpec.BooleanValue ALTERNATE_GOLEM_BELL;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("vat");
        WARPED_TUMOR_WARP = builder.comment("Points of warp held by the warped tumor.")
                .defineInRange("warped_tumor_warp", 50, 0, 10000);
        builder.pop();
        builder.push("planar");
        POCKET_PLANES = builder.comment("true: a planar vortex can be opened into a pocket plane. false: no pocket planes, and none of their research and recipes.")
                .define("pocket_planes", true);
        builder.pop();
        builder.push("construct");
        ALTERNATE_GOLEM_BELL = builder.comment("true: the golemancer's bell has an alternate recipe, for the case that another mod takes the place of its first one.")
                .define("alternate_golem_bell", true);
        builder.pop();
        SPEC = builder.build();
    }

    private HorizonsConfig() {
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC);
        ConditionWords.register(HorizonsLegacy.id("pocket_planes"), HorizonsConfig::pocketPlanes);
        ConditionWords.register(HorizonsLegacy.id("alternate_golem_bell"), HorizonsConfig::alternateGolemBell);
    }

    /** The server's option, on both sides. */
    public static boolean pocketPlanes() {
        SyncOptions server = SyncOptions.received();
        return server == null ? value(POCKET_PLANES) : server.pocketPlanes();
    }

    /** The server's option, on both sides. */
    public static boolean alternateGolemBell() {
        SyncOptions server = SyncOptions.received();
        return server == null ? value(ALTERNATE_GOLEM_BELL) : server.alternateGolemBell();
    }

    /** The server's option, on both sides. */
    public static int warpedTumorWarp() {
        SyncOptions server = SyncOptions.received();
        return server == null ? value(WARPED_TUMOR_WARP) : server.warpedTumorWarp();
    }

    /** Every option by its path ("section.name"), in the order of the file. */
    public static Map<String, ForgeConfigSpec.ConfigValue<?>> options() {
        Map<String, ForgeConfigSpec.ConfigValue<?>> found = new LinkedHashMap<>();
        collect(SPEC.getValues(), found);
        return found;
    }

    private static void collect(UnmodifiableConfig section, Map<String, ForgeConfigSpec.ConfigValue<?>> found) {
        for (Object value : section.valueMap().values()) {
            if (value instanceof ForgeConfigSpec.ConfigValue<?> option) {
                found.put(String.join(".", option.getPath()), option);
            } else if (value instanceof UnmodifiableConfig inner) {
                collect(inner, found);
            }
        }
    }

    /** Whether the option at this path has this value; a path that names no option is an error of the data. */
    static boolean matches(String path, JsonPrimitive expected) {
        ForgeConfigSpec.ConfigValue<?> option = options().get(path);
        if (option == null) {
            throw new IllegalArgumentException("No option '" + path + "', there are " + options().keySet());
        }
        Object value = value(option);
        return value instanceof Number number ? number.doubleValue() == expected.getAsDouble() : value.toString().equals(expected.getAsString());
    }

    /** An option's value; its default before the file is read. */
    private static <T> T value(ForgeConfigSpec.ConfigValue<T> option) {
        return SPEC.isLoaded() ? option.get() : option.getDefault();
    }
}
