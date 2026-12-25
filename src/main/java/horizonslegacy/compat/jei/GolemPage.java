package horizonslegacy.compat.jei;

import horizonslegacy.compat.GolemMaking;
import horizonslegacy.construct.AnimatedGolem;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.construct.GolemKind;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.aspect.AspectList;

/** A block and golem animation powder, and the golem they make, with its health and armour. */
final class GolemPage extends Page<GolemMaking> {
    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    private static final AspectList NONE = new AspectList();
    private static final String BLOCK = "block";
    private static final int WIDTH = 150;
    private static final int HEIGHT = 48;
    private static final int GOLEM_X = 76;
    private static final int GOLEM_SIZE = 40;
    private static final int NUMBERS_X = 118;

    private final IDrawable slot;

    GolemPage(IGuiHelper gui) {
        super(gui, HorizonsJei.ANIMATION, new ItemStack(ConstructContent.GOLEM_ANIMATION_POWDER.get()), WIDTH, HEIGHT);
        this.slot = gui.getSlotDrawable();
    }

    @Override
    AspectList aspects(GolemMaking making) {
        return NONE;
    }

    @Override
    int aspectsY(GolemMaking making) {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GolemMaking making, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 16).setBackground(slot, -1, -1).addItemStack(new ItemStack(ConstructContent.GOLEM_ANIMATION_POWDER.get()));
        builder.addSlot(RecipeIngredientRole.INPUT, 25, 16).setBackground(slot, -1, -1).setSlotName(BLOCK).addItemStacks(making.blocks());
    }

    @Override
    public void draw(GolemMaking making, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow(graphics, 48, 17);
        ItemStack shown = slots.findSlotByName(BLOCK).flatMap(view -> view.getDisplayedIngredient(VanillaTypes.ITEM_STACK)).orElse(making.blocks().get(0));
        if (shown.getItem() instanceof BlockItem item && Sketch.creature(ConstructContent.ANIMATED_GOLEM_ENTITY.get()) instanceof AnimatedGolem golem) {
            BlockState body = item.getBlock().defaultBlockState();
            if (golem.body() != body) {
                CompoundTag tag = new CompoundTag();
                tag.put("Block", NbtUtils.writeBlockState(body));
                golem.readAdditionalSaveData(tag);
            }
            Sketch.draw(graphics, golem, GOLEM_X, 4, GOLEM_SIZE, GOLEM_SIZE);
        }
        GolemKind kind = making.kind();
        number(graphics, 14, 52, 0, kind.health / 2f);
        if (kind.armour > 0) {
            number(graphics, 26, 34, 9, kind.armour);
        }
    }

    /** One of the game's own icons and a number. */
    private static void number(GuiGraphics graphics, int y, int u, int v, float number) {
        if (v == 0) {
            graphics.blit(ICONS, NUMBERS_X, y, 16, 0, 9, 9);
        }
        graphics.blit(ICONS, NUMBERS_X, y, u, v, 9, 9);
        String text = number == (int) number ? Integer.toString((int) number) : Float.toString(number);
        graphics.drawString(Minecraft.getInstance().font, text, NUMBERS_X + 11, y + 1, 0x505050, false);
    }
}
