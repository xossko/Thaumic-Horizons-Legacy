package horizonslegacy.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import horizonslegacy.HorizonsLegacy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.RecipeMatcher;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.recipe.InfusionPage;

/**
 * An infusion worked on what floats in the vat: items from the pedestals around it, essentia, instability and the
 * research that teaches it. The research book draws it as an infusion, with pictures of creatures where an infusion of
 * items has its items.
 */
public abstract class VatRecipe implements Recipe<Container>, InfusionPage {
    private final ResourceLocation id;
    private final Terms terms;

    protected VatRecipe(ResourceLocation id, Terms terms) {
        this.id = id;
        this.terms = terms;
    }

    /** What both kinds of vat recipe share. */
    public record Terms(String research, NonNullList<Ingredient> components, AspectList aspects, int instability) {
        static Terms read(ResourceLocation id, JsonObject json) {
            NonNullList<Ingredient> components = NonNullList.create();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "components")) {
                components.add(Ingredient.fromJson(element, false));
            }
            if (components.isEmpty()) {
                throw new JsonSyntaxException("A vat infusion needs at least one component: " + id);
            }
            AspectList aspects = new AspectList();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "aspects")) {
                JsonArray pair = GsonHelper.convertToJsonArray(element, "aspect");
                if (pair.size() != 2) {
                    throw new JsonSyntaxException("An aspect cost is [\"tag\", amount]: " + id);
                }
                aspects.add(aspect(pair.get(0).getAsString()), pair.get(1).getAsInt());
            }
            return new Terms(GsonHelper.getAsString(json, "research", ""), components, aspects,
                    GsonHelper.getAsInt(json, "instability", 0));
        }

        private static Aspect aspect(String tag) {
            Aspect aspect = Aspects.fromSave(tag);
            if (aspect == null) {
                throw new JsonSyntaxException("Unknown aspect " + tag);
            }
            return aspect;
        }

        static Terms read(FriendlyByteBuf buffer) {
            String research = buffer.readUtf();
            NonNullList<Ingredient> components = NonNullList.create();
            for (int left = buffer.readVarInt(); left > 0; left--) {
                components.add(Ingredient.fromNetwork(buffer));
            }
            AspectList aspects = new AspectList();
            for (int left = buffer.readVarInt(); left > 0; left--) {
                Aspect aspect = Aspects.fromSave(buffer.readUtf());
                int amount = buffer.readVarInt();
                if (aspect != null) {
                    aspects.add(aspect, amount);
                }
            }
            return new Terms(research, components, aspects, buffer.readVarInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(research);
            buffer.writeVarInt(components.size());
            components.forEach(component -> component.toNetwork(buffer));
            List<Aspect> kinds = aspects.aspects();
            buffer.writeVarInt(kinds.size());
            for (Aspect aspect : kinds) {
                buffer.writeUtf(aspect.tag());
                buffer.writeVarInt(aspects.get(aspect));
            }
            buffer.writeVarInt(instability);
        }
    }

    /** The research entry a player must have, or "" for none. */
    public final String research() {
        return terms.research();
    }

    /** The items the pedestals must hold, one each, in any order. */
    @Override
    public final List<Ingredient> components() {
        return terms.components();
    }

    /** The essentia it draws, in the order it draws it. A copy. */
    @Override
    public final AspectList aspects() {
        return new AspectList(terms.aspects());
    }

    @Override
    public final int instability() {
        return terms.instability();
    }

    /** One of the drawn animals (or the human) of the book's pages, under the name given. */
    static Picture picture(String drawing, Component name) {
        return Picture.of(HorizonsLegacy.id("textures/item/" + drawing + ".png"), name);
    }

    /** One of this mod's items, as the book shows it. */
    static Picture itemPicture(String id) {
        return Picture.of(new ItemStack(ForgeRegistries.ITEMS.getValue(HorizonsLegacy.id(id))));
    }

    final Terms terms() {
        return terms;
    }

    /** Whether the player has the research. */
    public final boolean isKnownBy(Player player) {
        return research().isEmpty() || ThaumicLegacyApi.knowledge().isComplete(player, research());
    }

    /** Whether these stacks (empty ones left out) are the components and nothing else, in any order. */
    public final boolean matches(List<ItemStack> offered) {
        List<ItemStack> held = new ArrayList<>(offered);
        held.removeIf(ItemStack::isEmpty);
        return held.size() == terms.components().size() && RecipeMatcher.findMatches(held, terms.components()) != null;
    }

    @Override
    public final boolean matches(Container container, Level level) {
        List<ItemStack> held = new ArrayList<>();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            held.add(container.getItem(slot));
        }
        return matches(held);
    }

    @Override
    public final NonNullList<Ingredient> getIngredients() {
        return terms.components();
    }

    /** Empty: what comes out is a changed creature, not an item. */
    @Override
    public final ItemStack assemble(Container container, RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    /** Empty: what comes out is a changed creature, not an item. */
    @Override
    public final ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public final boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** Keeps the infusions out of the vanilla recipe book. */
    @Override
    public final boolean isSpecial() {
        return true;
    }

    @Override
    public final ResourceLocation getId() {
        return id;
    }
}
