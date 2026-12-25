package horizonslegacy.compat.jei;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;

/** What all pages of this mod share: a title, a size, a row of the essentia they take. */
abstract class Page<T> implements IRecipeCategory<T> {
    private static final ResourceLocation FURNACE = new ResourceLocation("textures/gui/container/furnace.png");
    static final int ARROW_WIDTH = 22;
    private static final int ASPECT = 16;
    private static final int ASPECT_STEP = 20;

    private final RecipeType<T> type;
    private final IDrawable background;
    private final IDrawable icon;
    private final int width;

    Page(IGuiHelper gui, RecipeType<T> type, ItemStack icon, int width, int height) {
        this.type = type;
        this.background = gui.createBlankDrawable(width, height);
        this.icon = gui.createDrawableItemStack(icon);
        this.width = width;
    }

    /** The essentia the page asks for. */
    abstract AspectList aspects(T recipe);

    /** The top of the row of aspects. */
    abstract int aspectsY(T recipe);

    @Override
    public final RecipeType<T> getRecipeType() {
        return type;
    }

    @Override
    public final Component getTitle() {
        return Component.translatable("jei.horizonslegacy." + type.getUid().getPath());
    }

    @SuppressWarnings("removal")
    @Override
    public final IDrawable getBackground() {
        return background;
    }

    @Override
    public final IDrawable getIcon() {
        return icon;
    }

    static void arrow(GuiGraphics graphics, int x, int y) {
        graphics.blit(FURNACE, x, y, 80, 35, ARROW_WIDTH, 15);
    }

    private int aspectsX(int count) {
        return (width - count * ASPECT_STEP + ASPECT_STEP - ASPECT) / 2;
    }

    @Override
    public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        AspectList wanted = aspects(recipe);
        List<Aspect> kinds = wanted.aspects();
        for (int i = 0; i < kinds.size(); i++) {
            ThaumicLegacyApi.clientAspects().draw(graphics, kinds.get(i), aspectsX(kinds.size()) + i * ASPECT_STEP, aspectsY(recipe), wanted.get(kinds.get(i)));
        }
    }

    @SuppressWarnings("removal")
    @Override
    public List<Component> getTooltipStrings(T recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        List<Component> lines = new ArrayList<>();
        List<Aspect> kinds = aspects(recipe).aspects();
        for (int i = 0; i < kinds.size(); i++) {
            if (inside(mouseX, mouseY, aspectsX(kinds.size()) + i * ASPECT_STEP, aspectsY(recipe), ASPECT, ASPECT)) {
                lines.add(kinds.get(i).name().copy().withStyle(ChatFormatting.AQUA));
                lines.add(kinds.get(i).description().copy().withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
