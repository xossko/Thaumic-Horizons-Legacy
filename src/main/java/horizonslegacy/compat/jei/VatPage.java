package horizonslegacy.compat.jei;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.recipe.CreatureInfusionRecipe;
import horizonslegacy.recipe.SelfInfusionRecipe;
import horizonslegacy.recipe.VatRecipe;
import horizonslegacy.vat.VatContent;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.aspect.AspectList;

/**
 * An infusion in the vat: the vat from its front with the subject in it, the items of the pedestals round it, what comes
 * out beside it, then essentia and instability as the research book has them.
 */
abstract class VatPage<T extends VatRecipe> extends Page<T> {
    private static final int WIDTH = 168;
    private static final int HEIGHT = 146;
    private static final int TILE = 14;
    private static final int CENTER_X = 51;
    private static final int CENTER_Y = 55;
    private static final int VAT_X = CENTER_X - TILE * Vat.WIDE / 2;
    private static final int VAT_Y = CENTER_Y - TILE * Vat.TALL / 2;
    /** The liquid, inside the glass. */
    static final int LIQUID_X = VAT_X + 3;
    static final int LIQUID_Y = VAT_Y + TILE;
    static final int LIQUID_WIDTH = TILE * Vat.WIDE - 6;
    static final int LIQUID_HEIGHT = TILE * 2;
    private static final int RING_WIDTH = 42;
    private static final int RING_HEIGHT = 46;
    private static final int RESULT_X = 128;
    private static final int RESULT_WIDTH = 38;
    private static final int RESULT_HEIGHT = 40;

    /** The words for an instability from least to most, on light ground. */
    private static final int[] INSTABILITY = {0x4a4ac8, 0x4a4ac8, 0x8a1fa0, 0xa07800, 0xc05000, 0xb00000};

    private VatPage(IGuiHelper gui, RecipeType<T> type) {
        super(gui, type, new ItemStack(VatContent.MODIFIED_RUNIC_MATRIX.get()), WIDTH, HEIGHT);
    }

    @Override
    final AspectList aspects(T recipe) {
        return recipe.aspects();
    }

    @Override
    final int aspectsY(T recipe) {
        return 114;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
        List<Ingredient> parts = recipe.components();
        for (int i = 0; i < parts.size(); i++) {
            double angle = Math.PI * 2 * i / parts.size() - Math.PI / 2;
            int x = (int) Math.round(CENTER_X + RING_WIDTH * Math.cos(angle)) - 8;
            int y = (int) Math.round(CENTER_Y + RING_HEIGHT * Math.sin(angle)) - 8;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y).addIngredients(parts.get(i));
        }
    }

    /** What changes in a creature or a body, large, by the item that stands for it. */
    static void trait(IRecipeLayoutBuilder builder, String item) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(HorizonsLegacy.id(item)));
        builder.addSlot(RecipeIngredientRole.OUTPUT, RESULT_X + (RESULT_WIDTH - LargeItem.SIZE) / 2, CENTER_Y - LargeItem.SIZE / 2)
                .setCustomRenderer(VanillaTypes.ITEM_STACK, LargeItem.INSTANCE).addItemStack(stack);
    }

    @Override
    public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Vat.draw(graphics, VAT_X, VAT_Y, TILE);
        arrow(graphics, RESULT_X - ARROW_WIDTH - 2, CENTER_Y - 8);
        super.draw(recipe, slots, graphics, mouseX, mouseY);

        // the words are Thaumcraft's own, in the colours of a dark ground
        int step = Math.min(INSTABILITY.length - 1, recipe.instability() / 2);
        String word = ChatFormatting.stripFormatting(Component.translatable("tc.inst." + step).getString());
        var font = Minecraft.getInstance().font;
        String label = Component.translatable("tc.inst").getString().stripTrailing() + " ";
        int x = (WIDTH - font.width(label + word)) / 2;
        graphics.drawString(font, label, x, HEIGHT - 11, 0x505050, false);
        graphics.drawString(font, word, x + font.width(label), HEIGHT - 11, INSTABILITY[step], false);
    }

    /** An infusion of a creature. */
    static final class Creature extends VatPage<CreatureInfusionRecipe> {
        Creature(IGuiHelper gui) {
            super(gui, HorizonsJei.CREATURE_INFUSION);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, CreatureInfusionRecipe recipe, IFocusGroup focuses) {
            super.setRecipe(builder, recipe, focuses);
            List<ItemStack> subjects = CreatureSlot.eggs(recipe.shown());
            if (!subjects.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.INPUT, LIQUID_X, LIQUID_Y).setCustomRenderer(VanillaTypes.ITEM_STACK, new CreatureSlot(LIQUID_WIDTH, LIQUID_HEIGHT))
                        .addItemStacks(subjects);
            }
            if (recipe.trait() != null) {
                trait(builder, "creature_infusion_" + recipe.trait().id());
            } else {
                builder.addSlot(RecipeIngredientRole.OUTPUT, RESULT_X, CENTER_Y - RESULT_HEIGHT / 2)
                        .setCustomRenderer(VanillaTypes.ITEM_STACK, new CreatureSlot(RESULT_WIDTH, RESULT_HEIGHT))
                        .addItemStacks(CreatureSlot.eggs(List.of(recipe.creature())));
            }
        }
    }

    /** An infusion of the body the player will wake in. */
    static final class Self extends VatPage<SelfInfusionRecipe> {
        Self(IGuiHelper gui) {
            super(gui, HorizonsJei.SELF_INFUSION);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, SelfInfusionRecipe recipe, IFocusGroup focuses) {
            super.setRecipe(builder, recipe, focuses);
            trait(builder, "self_infusion_" + recipe.trait().id());
        }

        @Override
        public void draw(SelfInfusionRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            super.draw(recipe, slots, graphics, mouseX, mouseY);
            Sketch.draw(graphics, Minecraft.getInstance().player, LIQUID_X, LIQUID_Y, LIQUID_WIDTH, LIQUID_HEIGHT);
        }

        @Override
        public List<Component> getTooltipStrings(SelfInfusionRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
            return inside(mouseX, mouseY, LIQUID_X, LIQUID_Y, LIQUID_WIDTH, LIQUID_HEIGHT) ? List.of(Component.translatable("horizonslegacy.empty_shell"))
                    : super.getTooltipStrings(recipe, slots, mouseX, mouseY);
        }
    }
}
