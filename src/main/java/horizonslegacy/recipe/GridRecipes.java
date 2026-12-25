package horizonslegacy.recipe;

import horizonslegacy.HorizonsLegacy;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/** The crafting grid's recipes that no pattern can say. */
@Mod.EventBusSubscriber(modid = HorizonsLegacy.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GridRecipes {
    static final RecipeSerializer<VoidPuttyRecipe> VOID_PUTTY_REPAIR = new SimpleCraftingRecipeSerializer<>(VoidPuttyRecipe::new);
    static final RecipeSerializer<FocusDyeRecipe> FOCUS_DYEING = new SimpleCraftingRecipeSerializer<>(FocusDyeRecipe::new);

    private GridRecipes() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.RECIPE_SERIALIZER, serializers -> {
            serializers.register(HorizonsLegacy.id("void_putty_repair"), VOID_PUTTY_REPAIR);
            serializers.register(HorizonsLegacy.id("focus_illumination_dyeing"), FOCUS_DYEING);
        });
    }
}
