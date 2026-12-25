package horizonslegacy.compat;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.focus.IlluminationFocus;
import horizonslegacy.vat.CreatureJar;
import horizonslegacy.vat.VatContent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/** What this mod makes outside a grid. The golems of animated blocks are apart: {@link GolemMaking}. */
public final class Makings {
    private static final AspectList NONE = new AspectList();

    private Makings() {
    }

    /** All of them, read when the tags are there. */
    public static List<Making> all() {
        List<Making> all = new ArrayList<>();
        souls(all);
        vortex(all);
        growth(all);
        creatures(all);
        return all;
    }

    private static void souls(List<Making> all) {
        all.add(new Making(Making.Place.SOULS, "sieve", ours("soul_sieve"), "soulExtractor", of(Items.SOUL_SAND), NONE, one(new ItemStack(Items.SAND)), "sieve"));
        all.add(new Making(Making.Place.SOULS, "inspiratron", ours("inspiratron"), "soulKnowledge", of(Items.PAPER), NONE,
                one(new ItemStack(item(LegacyIds.Items.KNOWLEDGE_FRAGMENT))), "above_sieve"));
        List<ItemStack> souls = ForgeRegistries.VILLAGER_PROFESSIONS.getValues().stream()
                .filter(trade -> trade != VillagerProfession.NONE && trade != VillagerProfession.NITWIT).map(CreatureJar::ofSoul).toList();
        all.add(new Making(Making.Place.SOULS, "soulforge", ours("soulforge"), "soulAssembler", List.of(Ingredient.of(CreatureJar.empty())),
                new AspectList().add(Aspects.get("cognitio"), 10), List.of(souls), "above_sieve"));
    }

    private static void vortex(List<Making> all) {
        all.add(vortex("void_putty", "voidPutty", Ingredient.of(LegacyIds.ItemTags.VOID_METAL), ours("void_putty"), "vortex_wand"));
        all.add(vortex("crystalline_wand", "crystalWand", Ingredient.of(FocusContent.INERT_CRYSTAL_WAND.get()), FocusContent.crystallineWand(), "vortex_wand"));
        all.add(vortex("voidling", "voidGolem", Ingredient.of(item(HorizonsLegacy.id("golem_animation_powder"))), ours("animated_golem"), "vortex"));
        all.add(vortex("wisps", "wispSpawn", Ingredient.of(LegacyIds.ItemTags.SALIS_MUNDUS), egg(LegacyIds.Entities.WISP), "vortex"));
        all.add(vortex("pocket_plane", "pocketPlane", Ingredient.of(item(LegacyIds.Items.PRIMORDIAL_PEARL)),
                ours("planar_vortex").setHoverName(Component.translatable("tc.research_name.pocketPlane").withStyle(style -> style.withItalic(false))), "vortex"));
    }

    private static Making vortex(String name, String research, Ingredient thrown, ItemStack made, String note) {
        return new Making(Making.Place.VORTEX, name, ours("planar_vortex"), research, List.of(thrown), NONE, one(made), note);
    }

    private static void growth(List<Making> all) {
        grow(all, "cow", Items.BEEF, EntityType.COW);
        grow(all, "pig", Items.PORKCHOP, EntityType.PIG);
        grow(all, "chicken", Items.CHICKEN, EntityType.CHICKEN);
        grow(all, "sheep", Items.MUTTON, EntityType.SHEEP);
        grow(all, "rabbit", Items.RABBIT, EntityType.RABBIT);
        all.add(new Making(Making.Place.GROWTH, "body", ItemStack.EMPTY, "cloneSelf", of(VatContent.CORPSE_EFFIGY.get()),
                new AspectList().add(Aspects.get("victus"), 8).add(Aspects.get("sano"), 8), List.of(), ""));
    }

    private static void grow(List<Making> all, String name, Item sample, EntityType<?> creature) {
        all.add(new Making(Making.Place.GROWTH, name, ItemStack.EMPTY, "incarnationVat",
                List.of(Ingredient.of(sample), Ingredient.of(VatContent.NUTRIENT_MIX.get())), new AspectList().add(Aspects.get("victus"), 4), one(egg(creature)), ""));
    }

    private static void creatures(List<Making> all) {
        all.add(goods("chocolate_cow", "cowInfusion", of(Items.BUCKET), one(ours("chocolate_milk_bucket"))));
        all.add(goods("scholars_chicken", "chickenInfusion", List.of(), List.of(List.of(ours("tenebrous_egg")), List.of(new ItemStack(Items.FEATHER)))));
        all.add(goods("golden_chicken", "chickenInfusion", List.of(), one(ours("golden_egg"))));
        all.add(goods("chromatic_sheep", "sheepInfusion", of(Items.SHEARS), List.of(tagged(ItemTags.WOOL))));
        all.add(goods("self_shearing_sheep", "sheepInfusion", List.of(), List.of(tagged(ItemTags.WOOL))));
        all.add(goods("sheeder", "sheederInfusion", of(Items.SHEARS), one(new ItemStack(Items.STRING))));
        all.add(goods("ore_boar", "pigInfusion", List.of(Ingredient.of(Tags.Items.COBBLESTONE)), List.of(tagged(Tags.Items.NUGGETS_IRON),
                tagged(LegacyIds.Items.COPPER_NUGGET), tagged(LegacyIds.Items.QUICKSILVER_NUGGET))));
    }

    private static Making goods(String creature, String research, List<Ingredient> takes, List<List<ItemStack>> gives) {
        return new Making(Making.Place.CREATURES, creature, egg(HorizonsLegacy.id(creature)), research, takes, NONE, gives, "");
    }

    /** A focus of illumination and a dye, once for each colour. */
    public static List<CraftingRecipe> dyeings() {
        ItemStack focus = new ItemStack(FocusContent.FOCUS_ILLUMINATION.get());
        return Arrays.stream(DyeColor.values()).<CraftingRecipe>map(colour -> new ShapelessRecipe(HorizonsLegacy.id("focus_dyeing/" + colour.getSerializedName()), "",
                CraftingBookCategory.MISC, IlluminationFocus.withDye(focus.copy(), colour), NonNullList.of(Ingredient.EMPTY, Ingredient.of(focus), Ingredient.of(colour.getTag())))).toList();
    }

    // ---- stacks ----

    private static List<Ingredient> of(ItemLike item) {
        return List.of(Ingredient.of(item));
    }

    private static List<List<ItemStack>> one(ItemStack stack) {
        return List.of(List.of(stack));
    }

    private static List<ItemStack> tagged(TagKey<Item> tag) {
        return List.of(Ingredient.of(tag).getItems());
    }

    private static List<ItemStack> tagged(ResourceLocation id) {
        return List.of(new ItemStack(item(id)));
    }

    private static ItemStack egg(ResourceLocation creature) {
        return egg(ForgeRegistries.ENTITY_TYPES.getValue(creature));
    }

    private static ItemStack egg(EntityType<?> creature) {
        SpawnEggItem egg = ForgeSpawnEggItem.fromEntityType(creature);
        return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
    }

    private static Item item(ResourceLocation id) {
        return ForgeRegistries.ITEMS.getValue(id);
    }

    private static ItemStack ours(String id) {
        return new ItemStack(item(HorizonsLegacy.id(id)));
    }
}
