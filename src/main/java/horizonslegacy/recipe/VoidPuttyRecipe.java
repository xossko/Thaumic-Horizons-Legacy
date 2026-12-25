package horizonslegacy.recipe;

import horizonslegacy.planar.PlanarContent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;

/** A worn tool, weapon or piece of armour with void putty comes out whole, with all else it has. After Thaumic Horizons. */
public final class VoidPuttyRecipe extends CustomRecipe {
    public VoidPuttyRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return !worn(grid).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        ItemStack whole = worn(grid).copyWithCount(1);
        whole.setDamageValue(0);
        return whole;
    }

    /** The worn thing when the grid holds it, one putty and nothing else. */
    private static ItemStack worn(CraftingContainer grid) {
        ItemStack worn = ItemStack.EMPTY;
        boolean putty = false;
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            ItemStack stack = grid.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(PlanarContent.VOID_PUTTY.get()) && !putty) {
                putty = true;
            } else if (worn.isEmpty() && stack.isDamaged() && stack.isRepairable()) {
                worn = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return putty ? worn : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    /** Shown in the book and in recipe viewers, by one sword as an example. */
    @Override
    public boolean isSpecial() {
        return false;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        ItemStack worn = example();
        worn.setDamageValue(worn.getMaxDamage() / 2);
        return NonNullList.of(Ingredient.EMPTY, Ingredient.of(worn), Ingredient.of(PlanarContent.VOID_PUTTY.get()));
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return example();
    }

    private static ItemStack example() {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(LegacyIds.Items.ELEMENTAL_SWORD));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GridRecipes.VOID_PUTTY_REPAIR;
    }
}
