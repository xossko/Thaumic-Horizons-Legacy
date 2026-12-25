package horizonslegacy.recipe;

import horizonslegacy.focus.FocusContent;
import horizonslegacy.focus.IlluminationFocus;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;

/** The focus of illumination takes the colour of the dye crafted with it, and its light with it. After Thaumic Horizons. */
public final class FocusDyeRecipe extends CustomRecipe {
    public FocusDyeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return !dyed(grid).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        return dyed(grid);
    }

    /** The focus in its new colour, with all else it has, when the grid holds one focus, one dye and nothing else. */
    private static ItemStack dyed(CraftingContainer grid) {
        ItemStack focus = ItemStack.EMPTY;
        DyeColor colour = null;
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            ItemStack stack = grid.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            // the lookup by tag stops short of black
            DyeColor dye = stack.is(Tags.Items.DYES_BLACK) ? DyeColor.BLACK : DyeColor.getColor(stack);
            if (stack.is(FocusContent.FOCUS_ILLUMINATION.get()) && focus.isEmpty()) {
                focus = stack;
            } else if (dye != null && colour == null) {
                colour = dye;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return focus.isEmpty() || colour == null ? ItemStack.EMPTY : IlluminationFocus.withDye(focus.copyWithCount(1), colour);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GridRecipes.FOCUS_DYEING;
    }
}
