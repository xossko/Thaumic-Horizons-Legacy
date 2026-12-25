package horizonslegacy.compat.jei;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.compat.GolemMaking;
import horizonslegacy.compat.Making;
import horizonslegacy.compat.Makings;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.focus.IlluminationFocus;
import horizonslegacy.recipe.CreatureInfusionRecipe;
import horizonslegacy.recipe.SelfInfusionRecipe;
import horizonslegacy.recipe.VatRecipe;
import horizonslegacy.recipe.VatRecipes;
import horizonslegacy.soul.SoulContent;
import horizonslegacy.soul.client.InspiratronScreen;
import horizonslegacy.soul.client.SoulSieveScreen;
import horizonslegacy.vat.CreatureJar;
import horizonslegacy.vat.MorphicFingersMenu;
import horizonslegacy.vat.VatContent;
import horizonslegacy.vat.client.MorphicFingersScreen;
import horizonslegacy.vat.client.SeroconverterScreen;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** JEI finds this by its annotation. Recipes of Thaumic Legacy's kinds show in its own categories; here is what only this mod has. */
@JeiPlugin
public final class HorizonsJei implements IModPlugin {
    static final RecipeType<CreatureInfusionRecipe> CREATURE_INFUSION =
            RecipeType.create(HorizonsLegacy.MODID, "creature_infusion", CreatureInfusionRecipe.class);
    static final RecipeType<SelfInfusionRecipe> SELF_INFUSION = RecipeType.create(HorizonsLegacy.MODID, "self_infusion", SelfInfusionRecipe.class);
    static final RecipeType<GolemMaking> ANIMATION = RecipeType.create(HorizonsLegacy.MODID, "animation", GolemMaking.class);
    private static final Map<Making.Place, RecipeType<Making>> MAKINGS = Arrays.stream(Making.Place.values()).collect(Collectors.toMap(Function.identity(),
            place -> new RecipeType<>(place.id(), Making.class), (one, other) -> one, () -> new EnumMap<>(Making.Place.class)));

    @Override
    public ResourceLocation getPluginUid() {
        return HorizonsLegacy.id("jei");
    }

    /** JEI tells stacks of one item apart only where it is told to. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(SoulContent.SOUL_JAR.get().asItem(), (jar, context) ->
                CreatureJar.holdsSoul(jar) ? "soul" : CreatureJar.holdsCreature(jar) ? jar.getTagElement("BlockEntityTag").getCompound(CreatureJar.CREATURE).getString("id")
                        : IIngredientSubtypeInterpreter.NONE);
        registration.registerSubtypeInterpreter(FocusContent.FOCUS_ILLUMINATION.get(), (focus, context) -> IlluminationFocus.dye(focus).getSerializedName());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new VatPage.Creature(gui), new VatPage.Self(gui), new GolemPage(gui));
        MAKINGS.forEach((place, type) -> registration.addRecipeCategories(new MakingPage(gui, type, place, icon(place))));
    }

    private static ItemStack icon(Making.Place place) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(HorizonsLegacy.id(switch (place) {
            case SOULS -> "soul_sieve";
            case VORTEX -> "planar_vortex";
            case GROWTH -> "nutrient_mix";
            case CREATURES -> "chocolate_milk_bucket";
        })));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        registration.addRecipes(CREATURE_INFUSION, level.getRecipeManager().getAllRecipesFor(VatRecipes.creatureInfusion()));
        registration.addRecipes(SELF_INFUSION, level.getRecipeManager().getAllRecipesFor(VatRecipes.selfInfusion()));
        registration.addRecipes(ANIMATION, GolemMaking.all());
        registration.addRecipes(RecipeTypes.CRAFTING, Makings.dyeings());
        Map<Making.Place, List<Making>> makings = Makings.all().stream().collect(Collectors.groupingBy(Making::place));
        MAKINGS.forEach((place, type) -> registration.addRecipes(type, makings.getOrDefault(place, List.of())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(VatContent.MODIFIED_RUNIC_MATRIX.get()), CREATURE_INFUSION, SELF_INFUSION);
        registration.addRecipeCatalyst(new ItemStack(ConstructContent.GOLEM_ANIMATION_POWDER.get()), ANIMATION);
        for (String machine : List.of("soul_sieve", "inspiratron", "soulforge")) {
            registration.addRecipeCatalyst(new ItemStack(ForgeRegistries.ITEMS.getValue(HorizonsLegacy.id(machine))), MAKINGS.get(Making.Place.SOULS));
        }
        registration.addRecipeCatalyst(icon(Making.Place.VORTEX), MAKINGS.get(Making.Place.VORTEX));
    }

    /** The parts of our screens that lead to pages: the way from the grid to what is made, the sand, the page being written. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(MorphicFingersScreen.class, 134, 62, 22, 20, RecipeTypes.CRAFTING);
        registration.addRecipeClickArea(SoulSieveScreen.class, 91, 23, 35, 35, MAKINGS.get(Making.Place.SOULS));
        registration.addRecipeClickArea(InspiratronScreen.class, 66, 46, 44, 56, MAKINGS.get(Making.Place.SOULS));
        registration.addGuiContainerHandler(SeroconverterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(SeroconverterScreen screen) {
                return screen.drawers();
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(MorphicFingersMenu.class, VatContent.MORPHIC_FINGERS_MENU.get(), RecipeTypes.CRAFTING, MorphicFingersMenu.GRID, 9,
                MorphicFingersMenu.GRID + 9, 36);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<Learned.Kind<?>> kinds = new ArrayList<>(List.of(new Learned.Kind<>(CREATURE_INFUSION, VatRecipe::research),
                new Learned.Kind<>(SELF_INFUSION, VatRecipe::research), new Learned.Kind<>(ANIMATION, golem -> "golemPowder")));
        MAKINGS.values().forEach(type -> kinds.add(new Learned.Kind<>(type, Making::research)));
        Learned.watch(runtime, kinds);
    }

    @Override
    public void onRuntimeUnavailable() {
        Learned.stop();
        Sketch.forget();
    }
}
