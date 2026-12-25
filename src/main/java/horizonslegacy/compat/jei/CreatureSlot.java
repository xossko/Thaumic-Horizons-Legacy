package horizonslegacy.compat.jei;

import java.util.List;
import javax.annotation.Nullable;
import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.ForgeSpawnEggItem;

/** A slot of spawn eggs that shows the creature instead of its egg: what JEI looks up by the egg, the reader sees alive. */
record CreatureSlot(int width, int height) implements IIngredientRenderer<ItemStack> {
    private static final int MARGIN = 2;

    /** The eggs of those of these creatures that have one. */
    static List<ItemStack> eggs(List<EntityType<?>> creatures) {
        return creatures.stream().map(ForgeSpawnEggItem::fromEntityType).filter(egg -> egg != null).map(ItemStack::new).toList();
    }

    @Nullable
    private static EntityType<?> creature(ItemStack egg) {
        return egg.getItem() instanceof SpawnEggItem item ? item.getType(egg.getTag()) : null;
    }

    @Override
    public void render(GuiGraphics graphics, ItemStack egg) {
        EntityType<?> creature = creature(egg);
        if (creature == null || !Sketch.draw(graphics, creature, MARGIN, MARGIN, width - 2 * MARGIN, height - 2 * MARGIN)) {
            graphics.renderItem(egg, (width - 16) / 2, height - 16);
        }
    }

    @SuppressWarnings("removal")
    @Override
    public List<Component> getTooltip(ItemStack egg, TooltipFlag flag) {
        EntityType<?> creature = creature(egg);
        return List.of(creature == null ? egg.getHoverName() : creature.getDescription());
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }
}
