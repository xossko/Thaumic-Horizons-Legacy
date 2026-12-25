package horizonslegacy.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * The data condition {@code {"type": "horizonslegacy:config", "option": "planar.pocket_planes", "value": true}}: the option at
 * that path of {@link HorizonsConfig} has that value (true when "value" is left out).
 */
public record ConfigCondition(String option, JsonPrimitive value) implements ICondition {
    private static final ResourceLocation ID = HorizonsLegacy.id("config");

    /** In the registry event, where Forge registers its own: the table of conditions is not safe from several loading threads. */
    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> {
            if (event.getRegistryKey().equals(ForgeRegistries.Keys.RECIPE_SERIALIZERS)) {
                CraftingHelper.register(new Serializer());
            }
        });
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return HorizonsConfig.matches(option, value);
    }

    private static final class Serializer implements IConditionSerializer<ConfigCondition> {
        @Override
        public void write(JsonObject json, ConfigCondition condition) {
            json.addProperty("option", condition.option());
            json.add("value", condition.value());
        }

        @Override
        public ConfigCondition read(JsonObject json) {
            JsonPrimitive value = json.has("value") ? json.get("value").getAsJsonPrimitive() : new JsonPrimitive(true);
            return new ConfigCondition(GsonHelper.getAsString(json, "option"), value);
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    }
}
