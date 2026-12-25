package horizonslegacy.compat.jei;

import horizonslegacy.compat.Making;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import thaumiclegacy.api.aspect.AspectList;

/** Something made in the world: the maker, what it takes, what it gives. */
final class MakingPage extends Page<Making> {
    private static final int WIDTH = 168;
    /** The side of the picture of the maker, and of a creature that comes out. */
    private static final int PICTURE = 40;
    private static final int TOP = 2;
    private static final int TAKES_X = 58;
    private static final int ARROW_X = 80;
    private static final int GIVES_X = 110;
    private static final int STEP = 18;
    private static final int ASPECTS_Y = TOP + PICTURE + 4;
    private static final int ASPECTS_HEIGHT = 20;
    private static final int NOTE_LINES = 3;

    private final IDrawable slot;

    MakingPage(IGuiHelper gui, RecipeType<Making> type, Making.Place place, ItemStack icon) {
        super(gui, type, icon, WIDTH, height(place));
        this.slot = gui.getSlotDrawable();
    }

    /** Pages of machines and of the vat have a row for essentia, pages of machines and vortices lines of text. */
    private static int height(Making.Place place) {
        boolean essentia = place == Making.Place.SOULS || place == Making.Place.GROWTH;
        boolean text = place == Making.Place.SOULS || place == Making.Place.VORTEX;
        return ASPECTS_Y + (essentia ? ASPECTS_HEIGHT : 0) + (text ? NOTE_LINES * 9 + 2 : 0);
    }

    @Override
    AspectList aspects(Making making) {
        return making.aspects();
    }

    @Override
    int aspectsY(Making making) {
        return ASPECTS_Y;
    }

    @Override
    public ResourceLocation getRegistryName(Making making) {
        return making.id();
    }

    /** The top of a row of slots centred on the picture. */
    private static int top(int rows) {
        return TOP + (PICTURE - rows * STEP) / 2 + 1;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Making making, IFocusGroup focuses) {
        if (!making.at().isEmpty()) {
            picture(builder, RecipeIngredientRole.CATALYST, making.at(), 4);
        }
        List<Ingredient> takes = making.takes();
        for (int i = 0; i < takes.size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, TAKES_X, top(takes.size()) + i * STEP).setBackground(slot, -1, -1).addIngredients(takes.get(i));
        }
        List<List<ItemStack>> gives = making.gives();
        if (gives.size() == 1 && gives.get(0).size() == 1 && creature(gives.get(0).get(0))) {
            picture(builder, RecipeIngredientRole.OUTPUT, gives.get(0).get(0), GIVES_X);
            return;
        }
        for (int i = 0; i < gives.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, GIVES_X + 3 + i * STEP, top(1)).setBackground(slot, -1, -1).addItemStacks(gives.get(i));
        }
    }

    private static boolean creature(ItemStack stack) {
        return stack.getItem() instanceof SpawnEggItem;
    }

    private static void picture(IRecipeLayoutBuilder builder, RecipeIngredientRole role, ItemStack stack, int x) {
        boolean alive = creature(stack);
        int margin = alive ? 0 : (PICTURE - LargeItem.SIZE) / 2;
        IRecipeSlotBuilder picture = builder.addSlot(role, x + margin, TOP + margin);
        (alive ? picture.setCustomRenderer(VanillaTypes.ITEM_STACK, new CreatureSlot(PICTURE, PICTURE))
                : picture.setCustomRenderer(VanillaTypes.ITEM_STACK, LargeItem.INSTANCE)).addItemStack(stack);
    }

    @Override
    public void draw(Making making, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        if (making.at().isEmpty()) {
            Vat.draw(graphics, 8, TOP, PICTURE / Vat.TALL);
        }
        if (making.gives().isEmpty()) {
            Sketch.draw(graphics, Minecraft.getInstance().player, GIVES_X, TOP, PICTURE, PICTURE);
        }
        arrow(graphics, ARROW_X, TOP + (PICTURE - 15) / 2);
        super.draw(making, slots, graphics, mouseX, mouseY);
        if (!making.note().isEmpty()) {
            graphics.drawWordWrap(Minecraft.getInstance().font, Component.translatable("jei.horizonslegacy.note." + making.note()), 2,
                    making.aspects().isEmpty() ? ASPECTS_Y : ASPECTS_Y + ASPECTS_HEIGHT, WIDTH - 4, 0x505050);
        }
    }

    @Override
    public List<Component> getTooltipStrings(Making making, IRecipeSlotsView slots, double mouseX, double mouseY) {
        return making.gives().isEmpty() && inside(mouseX, mouseY, GIVES_X, TOP, PICTURE, PICTURE) ? List.of(Component.translatable("horizonslegacy.empty_shell"))
                : super.getTooltipStrings(making, slots, mouseX, mouseY);
    }
}
