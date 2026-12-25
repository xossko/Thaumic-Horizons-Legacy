package horizonslegacy.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * An infusion of the player's own body in the vat, which gives the player a trait. The recipes are Thaumic Horizons'
 * (Kentington).
 *
 * <pre>
 * {"type": "horizonslegacy:self_infusion", "research": "synthSkin", "components": [{"item": "minecraft:vine"}],
 *  "aspects": [["herba", 32]], "instability": 6, "result": {"trait": "synthskin"}}
 * </pre>
 */
public final class SelfInfusionRecipe extends VatRecipe {
    private static final List<Picture> BODY = List.of(picture("human", Component.translatable("horizonslegacy.empty_shell")));

    private final SelfTrait trait;
    private List<Picture> after = List.of();

    SelfInfusionRecipe(ResourceLocation id, Terms terms, SelfTrait trait) {
        super(id, terms);
        this.trait = trait;
    }

    public SelfTrait trait() {
        return trait;
    }

    /** The soulless body the player will wake in. */
    @Override
    public List<Picture> centralPictures() {
        return BODY;
    }

    /** The trait's own picture. */
    @Override
    public List<Picture> resultPictures() {
        if (after.isEmpty()) {
            after = List.of(itemPicture("self_infusion_" + trait.id()));
        }
        return after;
    }

    /** The infusion these pedestal items work on this player, if there is one. */
    public static Optional<SelfInfusionRecipe> find(Level level, Player player, List<ItemStack> offered) {
        return level.getRecipeManager().getAllRecipesFor(VatRecipes.selfInfusion()).stream()
                .filter(recipe -> recipe.matches(offered) && recipe.isKnownBy(player))
                .findFirst();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<?> getType() {
        return VatRecipes.selfInfusion();
    }

    static final class Serializer implements RecipeSerializer<SelfInfusionRecipe> {
        static final Serializer INSTANCE = new Serializer();

        @Override
        public SelfInfusionRecipe fromJson(ResourceLocation id, JsonObject json) {
            String name = GsonHelper.getAsString(GsonHelper.getAsJsonObject(json, "result"), "trait");
            SelfTrait trait = SelfTrait.byId(name);
            if (trait == null) {
                throw new JsonSyntaxException("Unknown trait " + name);
            }
            return new SelfInfusionRecipe(id, Terms.read(id, json), trait);
        }

        @Override
        public SelfInfusionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new SelfInfusionRecipe(id, Terms.read(buffer), buffer.readEnum(SelfTrait.class));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, SelfInfusionRecipe recipe) {
            recipe.terms().write(buffer);
            buffer.writeEnum(recipe.trait);
        }
    }
}
