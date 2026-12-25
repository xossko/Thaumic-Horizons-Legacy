package horizonslegacy.recipe;

import horizonslegacy.HorizonsLegacy;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/** The recipe types of the vat, read from data/&lt;namespace&gt;/recipes and sent to clients as vanilla recipes are. */
@Mod.EventBusSubscriber(modid = HorizonsLegacy.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class VatRecipes {
    private static final RecipeType<CreatureInfusionRecipe> CREATURE_INFUSION =
            RecipeType.simple(HorizonsLegacy.id("creature_infusion"));
    private static final RecipeType<SelfInfusionRecipe> SELF_INFUSION = RecipeType.simple(HorizonsLegacy.id("self_infusion"));

    private VatRecipes() {
    }

    public static RecipeType<CreatureInfusionRecipe> creatureInfusion() {
        return CREATURE_INFUSION;
    }

    public static RecipeType<SelfInfusionRecipe> selfInfusion() {
        return SELF_INFUSION;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.RECIPE_TYPE, types -> {
            types.register(HorizonsLegacy.id("creature_infusion"), CREATURE_INFUSION);
            types.register(HorizonsLegacy.id("self_infusion"), SELF_INFUSION);
        });
        event.register(Registries.RECIPE_SERIALIZER, serializers -> {
            serializers.register(HorizonsLegacy.id("creature_infusion"), CreatureInfusionRecipe.Serializer.INSTANCE);
            serializers.register(HorizonsLegacy.id("self_infusion"), SelfInfusionRecipe.Serializer.INSTANCE);
        });
    }
}
