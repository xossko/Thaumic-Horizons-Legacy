package horizonslegacy.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import horizonslegacy.HorizonsLegacy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * An infusion of the creature in the vat: it becomes another creature, or stays what it is and gains a trait. The
 * recipes are Thaumic Horizons' (Kentington).
 *
 * <pre>
 * {"type": "horizonslegacy:creature_infusion", "research": "cowInfusion", "subject": {"entity": "minecraft:cow"},
 *  "components": [{"item": "minecraft:sugar"}], "aspects": [["fames", 4]], "instability": 2,
 *  "result": {"entity": "horizonslegacy:chocolate_cow"}}
 * </pre>
 *
 * The subject is an entity, a tag of entities, or left out: any creature. The result is an entity or a trait. The
 * creatures of {@link #REFUSES_TRAITS} take no trait, whatever the recipe.
 */
public final class CreatureInfusionRecipe extends VatRecipe {
    /** Creatures no trait can be infused into. */
    public static final TagKey<EntityType<?>> REFUSES_TRAITS =
            TagKey.create(Registries.ENTITY_TYPE, HorizonsLegacy.id("refuses_traits"));

    /** The drawing that stands for a creature in the book. Any other creature is shown by its spawn egg. */
    private static final Map<String, String> DRAWINGS = Map.ofEntries(Map.entry("minecraft:cow", "cow"),
            Map.entry("minecraft:pig", "pig"), Map.entry("minecraft:sheep", "sheep"), Map.entry("minecraft:chicken", "chicken"),
            Map.entry("minecraft:cat", "cat"), Map.entry("minecraft:ocelot", "cat"), Map.entry("minecraft:wolf", "wolf"),
            Map.entry("minecraft:horse", "horse"), Map.entry("minecraft:donkey", "horse"), Map.entry("minecraft:mule", "horse"),
            Map.entry("minecraft:spider", "spider"), Map.entry("horizonslegacy:endersteed", "horse"));
    /** The creatures that take turns on the page of an infusion any creature takes. */
    private static final List<EntityType<?>> EXAMPLES = List.of(EntityType.COW, EntityType.PIG, EntityType.SHEEP,
            EntityType.CHICKEN, EntityType.CAT, EntityType.WOLF, EntityType.HORSE);

    @Nullable
    private final EntityType<?> subject;
    @Nullable
    private final TagKey<EntityType<?>> subjects;
    @Nullable
    private final EntityType<?> creature;
    @Nullable
    private final CreatureTrait trait;
    // made when the book first asks: a tag's creatures are known only after the recipes are
    private List<Picture> before = List.of();
    private List<Picture> after = List.of();

    CreatureInfusionRecipe(ResourceLocation id, Terms terms, @Nullable EntityType<?> subject,
            @Nullable TagKey<EntityType<?>> subjects, @Nullable EntityType<?> creature, @Nullable CreatureTrait trait) {
        super(id, terms);
        this.subject = subject;
        this.subjects = subjects;
        this.creature = creature;
        this.trait = trait;
    }

    /** The creature that comes out, when the infusion changes it into another; else {@link #trait()} is set. */
    @Nullable
    public EntityType<?> creature() {
        return creature;
    }

    /** The trait gained, when the creature stays what it is; else {@link #creature()} is set. */
    @Nullable
    public CreatureTrait trait() {
        return trait;
    }

    /** Whether this creature can be the one in the vat. */
    public boolean accepts(EntityType<?> type) {
        if (trait != null && type.is(REFUSES_TRAITS)) {
            return false;
        }
        return subject != null ? subject == type : subjects == null || type.is(subjects);
    }

    /** Whether any creature will do, so that a page shows no one in particular. */
    public boolean acceptsAny() {
        return subject == null && subjects == null;
    }

    /** The creatures a page shows as the subject; empty when any will do. */
    public List<EntityType<?>> subjects() {
        if (subject != null) {
            return List.of(subject);
        }
        return subjects == null ? List.of() : ForgeRegistries.ENTITY_TYPES.tags().getTag(subjects).stream().toList();
    }

    @Override
    public List<Picture> centralPictures() {
        if (before.isEmpty()) {
            before = shown().stream().map(type -> picture(type, type.getDescription())).toList();
        }
        return before;
    }

    /** The trait's own picture, or the subject's under the name of the creature it becomes. */
    @Override
    public List<Picture> resultPictures() {
        if (after.isEmpty()) {
            after = trait != null ? List.of(itemPicture("creature_infusion_" + trait.id()))
                    : shown().stream().map(type -> picture(type, creature.getDescription())).toList();
        }
        return after;
    }

    /** The creatures to show: those it takes, or some examples when it takes any. */
    public List<EntityType<?>> shown() {
        return acceptsAny() ? EXAMPLES : subjects();
    }

    private static Picture picture(EntityType<?> type, Component name) {
        String drawing = DRAWINGS.get(EntityType.getKey(type).toString());
        SpawnEggItem egg = drawing == null ? ForgeSpawnEggItem.fromEntityType(type) : null;
        return egg != null ? Picture.of(new ItemStack(egg)) : picture(drawing == null ? "cat" : drawing, name);
    }

    /** The infusion these pedestal items work on this creature for this player, if there is one. */
    public static Optional<CreatureInfusionRecipe> find(Level level, Player player, EntityType<?> type, List<ItemStack> offered) {
        return level.getRecipeManager().getAllRecipesFor(VatRecipes.creatureInfusion()).stream()
                .filter(recipe -> recipe.accepts(type) && recipe.matches(offered) && recipe.isKnownBy(player))
                .findFirst();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<?> getType() {
        return VatRecipes.creatureInfusion();
    }

    static final class Serializer implements RecipeSerializer<CreatureInfusionRecipe> {
        static final Serializer INSTANCE = new Serializer();

        @Override
        public CreatureInfusionRecipe fromJson(ResourceLocation id, JsonObject json) {
            Terms terms = Terms.read(id, json);
            EntityType<?> subject = null;
            TagKey<EntityType<?>> subjects = null;
            if (json.has("subject")) {
                JsonObject from = GsonHelper.getAsJsonObject(json, "subject");
                if (from.has("tag")) {
                    subjects = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(GsonHelper.getAsString(from, "tag")));
                } else {
                    subject = entity(GsonHelper.getAsString(from, "entity"));
                }
            }
            JsonObject result = GsonHelper.getAsJsonObject(json, "result");
            if (result.has("trait")) {
                String name = GsonHelper.getAsString(result, "trait");
                CreatureTrait trait = CreatureTrait.byId(name);
                if (trait == null) {
                    throw new JsonSyntaxException("Unknown creature trait " + name);
                }
                return new CreatureInfusionRecipe(id, terms, subject, subjects, null, trait);
            }
            return new CreatureInfusionRecipe(id, terms, subject, subjects, entity(GsonHelper.getAsString(result, "entity")), null);
        }

        // the registry answers an unknown id with a pig, so the id is checked first
        private static EntityType<?> entity(String name) {
            ResourceLocation id = new ResourceLocation(name);
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
                throw new JsonSyntaxException("Unknown entity " + name);
            }
            return ForgeRegistries.ENTITY_TYPES.getValue(id);
        }

        @Override
        public CreatureInfusionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Terms terms = Terms.read(buffer);
            EntityType<?> subject = buffer.readNullable(from -> from.readRegistryIdUnsafe(ForgeRegistries.ENTITY_TYPES));
            ResourceLocation tag = buffer.readNullable(FriendlyByteBuf::readResourceLocation);
            EntityType<?> creature = buffer.readNullable(from -> from.readRegistryIdUnsafe(ForgeRegistries.ENTITY_TYPES));
            CreatureTrait trait = buffer.readNullable(from -> from.readEnum(CreatureTrait.class));
            return new CreatureInfusionRecipe(id, terms, subject, tag == null ? null : TagKey.create(Registries.ENTITY_TYPE, tag),
                    creature, trait);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, CreatureInfusionRecipe recipe) {
            recipe.terms().write(buffer);
            buffer.writeNullable(recipe.subject, (to, type) -> to.writeRegistryIdUnsafe(ForgeRegistries.ENTITY_TYPES, type));
            buffer.writeNullable(recipe.subjects == null ? null : recipe.subjects.location(), FriendlyByteBuf::writeResourceLocation);
            buffer.writeNullable(recipe.creature, (to, type) -> to.writeRegistryIdUnsafe(ForgeRegistries.ENTITY_TYPES, type));
            buffer.writeNullable(recipe.trait, FriendlyByteBuf::writeEnum);
        }
    }
}
