package horizonslegacy.vat;

import horizonslegacy.core.AreaRegister;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.core.PlainEffect;
import horizonslegacy.recipe.CreatureTrait;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.vat.client.VatClientMessages;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The curative vat and what is grown, healed and changed in it: injections, infused creatures and infused people. */
public final class VatContent {
    private static final AreaRegister REGISTER = new AreaRegister();
    /** What a creature can be infused with, in the order of Thaumic Horizons' numbers from 1. */
    public static final List<String> CREATURE_INFUSIONS = List.of("quicksilver_limbs", "thaumium_claws", "awakened_blood", "diamondflesh", "enderheart",
            "shock_skin", "instilled_loyalty", "runic_hide", "eldritch_fangs", "portability");
    /** What people can infuse themselves with, in the order of Thaumic Horizons' numbers from 1. */
    public static final List<String> SELF_INFUSIONS = List.of("quicksilver_limbs", "morphic_fingers", "awakened_blood", "diamondflesh", "silverwood_heart",
            "synthskin", "amphibious_breath", "warped_tumor", "spider_climb", "chameleon_skin");

    // ---- blocks ----

    public static final RegistryObject<Block> SEROCONVERTER = REGISTER.block("seroconverter",
            () -> new SeroconverterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1f, 0.6f).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> MODIFIED_RUNIC_MATRIX = REGISTER.block("modified_runic_matrix",
            () -> new ModifiedRunicMatrixBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2f, 1.2f).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> VAT_CASING = REGISTER.bareBlock("vat_casing", () -> new VatCasingBlock(vat().sound(SoundType.WOOD)
            .emissiveRendering((state, level, pos) -> VatCasingBlock.ownLight.getAsBoolean())));
    public static final RegistryObject<Block> VAT_GLASS = REGISTER.bareBlock("vat_glass", () -> new VatGlassBlock(vat().sound(SoundType.GLASS)));
    public static final RegistryObject<Block> VAT_INTERIOR = REGISTER.bareBlock("vat_interior", () -> new VatInteriorBlock(vat().sound(SoundType.GLASS).noCollission()));

    private static BlockBehaviour.Properties vat() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3f, 9f).lightLevel(state -> 8).noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    public static final RegistryObject<BlockEntityType<SeroconverterBlockEntity>> SEROCONVERTER_ENTITY = REGISTER.blockEntity("seroconverter",
            SeroconverterBlockEntity::new, SEROCONVERTER);
    public static final RegistryObject<BlockEntityType<ModifiedRunicMatrixBlockEntity>> MODIFIED_RUNIC_MATRIX_ENTITY = REGISTER.blockEntity(
            "modified_runic_matrix", ModifiedRunicMatrixBlockEntity::new, MODIFIED_RUNIC_MATRIX);
    public static final RegistryObject<BlockEntityType<VatBlockEntity>> VAT = REGISTER.blockEntity("vat", VatBlockEntity::new, VAT_CASING);
    public static final RegistryObject<BlockEntityType<VatPartBlockEntity>> VAT_PART = REGISTER.blockEntity("vat_part", VatPartBlockEntity::new, VAT_CASING,
            VAT_GLASS, VAT_INTERIOR);
    public static final RegistryObject<BlockEntityType<VatConnectorBlockEntity>> VAT_CONNECTOR = REGISTER.blockEntity("vat_connector",
            VatConnectorBlockEntity::new, VAT_CASING);

    // ---- items ----

    public static final RegistryObject<Item> WARDED_SYRINGE = item("warded_syringe", WardedSyringeItem::new);
    public static final RegistryObject<Item> BLOOD_SYRINGE = item("blood_syringe", Item::new);
    public static final RegistryObject<Item> BLOOD_PHIAL = item("blood_phial", Item::new);
    public static final RegistryObject<Item> BLOOD_SAMPLE = item("blood_sample", BloodSampleItem::new);
    public static final RegistryObject<Item> INJECTION = item("injection", properties -> new InjectionItem(properties.stacksTo(1), false));
    public static final RegistryObject<Item> BLAST_PHIAL = item("blast_phial", properties -> new InjectionItem(properties.stacksTo(1), true));
    public static final RegistryObject<Item> INJECTOR = item("injector", properties -> new InjectorItem(properties.durability(1000)));
    public static final RegistryObject<Item> CORPSE_EFFIGY = item("corpse_effigy", properties -> new Item(properties.stacksTo(1)));
    public static final RegistryObject<Item> NUTRIENT_MIX = item("nutrient_mix", Item::new);
    public static final RegistryObject<Item> SUICIDE_INJECTION = item("suicide_injection", SuicideInjectionItem::new);
    /** For creative play: each infuses the creature clicked, by the infusion's name. */
    public static final Map<String, RegistryObject<Item>> CREATURE_INFUSION_ITEMS = infusionItems("creature_infusion_", CREATURE_INFUSIONS,
            (properties, id) -> new InfusionItem.OfCreature(properties, CreatureTrait.byId(id)));
    /** For creative play: each infuses its user, by the infusion's name. */
    public static final Map<String, RegistryObject<Item>> SELF_INFUSION_ITEMS = infusionItems("self_infusion_", SELF_INFUSIONS,
            (properties, id) -> new InfusionItem.OfSelf(properties, SelfTrait.byId(id)));

    private static RegistryObject<Item> item(String id, Function<Item.Properties, Item> maker) {
        return REGISTER.items.register(id, () -> maker.apply(new Item.Properties()));
    }

    private static Map<String, RegistryObject<Item>> infusionItems(String prefix, List<String> infusions, BiFunction<Item.Properties, String, Item> maker) {
        Map<String, RegistryObject<Item>> made = new LinkedHashMap<>();
        infusions.forEach(infusion -> made.put(infusion, item(prefix + infusion, properties -> maker.apply(properties.rarity(Rarity.EPIC), infusion))));
        return java.util.Collections.unmodifiableMap(made);
    }

    // ---- creatures ----

    public static final RegistryObject<EntityType<ChromaticSheep>> CHROMATIC_SHEEP = creature("chromatic_sheep", ChromaticSheep::new, 0.9f, 1.3f);
    public static final RegistryObject<EntityType<SelfShearingSheep>> SELF_SHEARING_SHEEP = creature("self_shearing_sheep", SelfShearingSheep::new, 0.9f, 1.3f);
    public static final RegistryObject<EntityType<GuardianPanther>> GUARDIAN_PANTHER = creature("guardian_panther", GuardianPanther::new, 1.2f, 1.6f);
    public static final RegistryObject<EntityType<Gravekeeper>> GRAVEKEEPER = creature("gravekeeper", Gravekeeper::new, 0.6f, 0.7f);
    public static final RegistryObject<EntityType<Familiar>> FAMILIAR = creature("familiar", Familiar::new, 0.6f, 0.7f);
    public static final RegistryObject<EntityType<ChocolateCow>> CHOCOLATE_COW = creature("chocolate_cow", ChocolateCow::new, 0.9f, 1.4f);
    public static final RegistryObject<EntityType<ScholarsChicken>> SCHOLARS_CHICKEN = creature("scholars_chicken", ScholarsChicken::new, 0.4f, 0.7f);
    public static final RegistryObject<EntityType<GoldenChicken>> GOLDEN_CHICKEN = creature("golden_chicken", GoldenChicken::new, 0.4f, 0.7f);
    public static final RegistryObject<EntityType<OreBoar>> ORE_BOAR = creature("ore_boar", OreBoar::new, 0.9f, 0.9f);
    public static final RegistryObject<EntityType<Taintfeeder>> TAINTFEEDER = creature("taintfeeder", Taintfeeder::new, 0.9f, 0.9f);
    public static final RegistryObject<EntityType<Endersteed>> ENDERSTEED = creature("endersteed", Endersteed::new, 1.3964844f, 1.6f);
    public static final RegistryObject<EntityType<Seawolf>> SEAWOLF = creature("seawolf", Seawolf::new, 0.6f, 0.85f);
    public static final RegistryObject<EntityType<NetherHound>> NETHER_HOUND = REGISTER.entity("nether_hound",
            () -> EntityType.Builder.of(NetherHound::new, MobCategory.CREATURE).sized(0.6f, 0.85f).fireImmune().clientTrackingRange(10));
    public static final RegistryObject<EntityType<LunarWolf>> LUNAR_WOLF = creature("lunar_wolf", LunarWolf::new, 0.6f, 0.85f);
    public static final RegistryObject<EntityType<UndeadHorse>> UNDEAD_HORSE = creature("undead_horse", UndeadHorse::new, 1.3964844f, 1.6f);
    public static final RegistryObject<EntityType<UndeadSkeletalHorse>> UNDEAD_SKELETAL_HORSE = creature("undead_skeletal_horse", UndeadSkeletalHorse::new,
            1.3964844f, 1.6f);
    public static final RegistryObject<EntityType<Sheeder>> SHEEDER = creature("sheeder", Sheeder::new, 1.4f, 0.9f);

    /** A flame of the nether hound's breath. */
    public static final RegistryObject<EntityType<HoundEmber>> HOUND_EMBER = REGISTER.entity("hound_ember",
            () -> EntityType.Builder.<HoundEmber>of(HoundEmber::new, MobCategory.MISC).noSave().fireImmune().sized(0.25f, 0.25f).clientTrackingRange(4)
                    .updateInterval(10));

    public static final RegistryObject<EntityType<SyringeEntity>> SYRINGE = REGISTER.entity("syringe",
            () -> EntityType.Builder.<SyringeEntity>of(SyringeEntity::new, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(20));
    public static final RegistryObject<EntityType<BlastPhialEntity>> BLAST_PHIAL_ENTITY = REGISTER.entity("blast_phial",
            () -> EntityType.Builder.<BlastPhialEntity>of(BlastPhialEntity::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10));

    private static <T extends net.minecraft.world.entity.Mob> RegistryObject<EntityType<T>> creature(String id, EntityType.EntityFactory<T> maker, float width,
            float height) {
        return REGISTER.entity(id, () -> EntityType.Builder.of(maker, MobCategory.CREATURE).sized(width, height).clientTrackingRange(10));
    }

    static {
        int spots = 0xA500FF;
        REGISTER.spawnEgg(CHROMATIC_SHEEP, 0xF29AC0, spots);
        REGISTER.spawnEgg(SELF_SHEARING_SHEEP, 0xE6D9C4, spots);
        REGISTER.spawnEgg(GUARDIAN_PANTHER, 0xFFC300, spots);
        REGISTER.spawnEgg(GRAVEKEEPER, 0xFFFF00, spots);
        REGISTER.spawnEgg(FAMILIAR, 0x000000, spots);
        REGISTER.spawnEgg(CHOCOLATE_COW, 0x844000, spots);
        REGISTER.spawnEgg(SCHOLARS_CHICKEN, 0x2B3A5C, spots);
        REGISTER.spawnEgg(GOLDEN_CHICKEN, 0xD3B000, spots);
        REGISTER.spawnEgg(ORE_BOAR, 0x939393, spots);
        REGISTER.spawnEgg(TAINTFEEDER, 0x3A005B, spots);
        REGISTER.spawnEgg(ENDERSTEED, spots, spots);
        REGISTER.spawnEgg(SEAWOLF, 0x000020, spots);
        REGISTER.spawnEgg(NETHER_HOUND, 0xFF0A00, spots);
        REGISTER.spawnEgg(LUNAR_WOLF, 0xFFFFFF, spots);
        REGISTER.spawnEgg(UNDEAD_HORSE, 0x5E7F4E, spots);
        REGISTER.spawnEgg(UNDEAD_SKELETAL_HORSE, 0xC4C0A6, spots);
        REGISTER.spawnEgg(SHEEDER, 0xB08E78, spots);
    }

    // ---- effects ----

    public static final RegistryObject<MobEffect> VIS_BOOST = effect("vis_boost", 6697847, colour -> new PlainEffect(MobEffectCategory.BENEFICIAL, colour));
    public static final RegistryObject<MobEffect> VIS_GENERATION = effect("vis_generation", 5701759, VatEffects::visGeneration);
    public static final RegistryObject<MobEffect> ITEM_VACUUM = effect("item_vacuum", 4210752, VatEffects::itemVacuum);
    public static final RegistryObject<MobEffect> STATIC_SHOCK = effect("static_shock", 11513861, VatEffects::staticShock);
    public static final RegistryObject<MobEffect> PHOTOSYNTHESIS = effect("photosynthesis", 3253280, VatEffects::photosynthesis);

    private static RegistryObject<MobEffect> effect(String id, int colour, IntFunction<MobEffect> maker) {
        return REGISTER.effects.register(id, () -> maker.apply(colour));
    }

    // ---- menus ----

    public static final RegistryObject<MenuType<SeroconverterMenu>> SEROCONVERTER_MENU = REGISTER.menu("seroconverter", SeroconverterMenu::new);
    public static final RegistryObject<MenuType<InjectorMenu>> INJECTOR_MENU = REGISTER.menu("injector", InjectorMenu::new);
    public static final RegistryObject<MenuType<VatMenu>> VAT_MENU = REGISTER.menu("vat", VatMenu::new);
    public static final RegistryObject<MenuType<MorphicFingersMenu>> MORPHIC_FINGERS_MENU = REGISTER.menu("morphic_fingers", MorphicFingersMenu::new);

    private VatContent() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        modBus.addListener(VatContent::attributes);
        modBus.addListener(VatCapabilities::register);
        modBus.addListener(VatContent::setup);
        for (Class<?> events : List.of(VatCapabilities.class, CreatureTraitEvents.class, SelfTraitEvents.class, Reincarnation.class, CreatureTool.Clicks.class)) {
            MinecraftForge.EVENT_BUS.register(events);
        }
    }

    /** A wand on any block a vat is made of tries to form one. */
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (Block part : List.of(Blocks.GLASS, VatShape.planks(), VatShape.construct())) {
                ThaumicLegacyApi.wands().registerBlockTrigger(part, VatShape::form);
            }
            ThaumicLegacyApi.wands().addDiscount(VatEffects::discount);
            DispenserBlock.registerBehavior(INJECTION.get(), new InjectionItem.Shot());
            DispenserBlock.registerBehavior(BLAST_PHIAL.get(), new InjectionItem.Shot());
        });
    }

    /** The area's messages. */
    public static void packets(HorizonsNetwork.Registrar packets) {
        packets.toClient(CreatureTraitsMessage.class, CreatureTraitsMessage::write, CreatureTraitsMessage::read, message -> VatClientMessages.traits(message));
        packets.toClient(SelfTraitsMessage.class, SelfTraitsMessage::write, SelfTraitsMessage::read, message -> VatClientMessages.traits(message));
        packets.toClient(WakingMessage.class, WakingMessage::write, WakingMessage::read, message -> VatClientMessages.wake());
        packets.toServer(BodyKeyMessage.class, BodyKeyMessage::write, BodyKeyMessage::read, (player, message) -> message.obey(player));
        packets.toServer(SeroconverterMessage.class, SeroconverterMessage::write, SeroconverterMessage::read, (player, message) -> message.obey(player));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(CHROMATIC_SHEEP.get(), Sheep.createAttributes().build());
        event.put(SELF_SHEARING_SHEEP.get(), Sheep.createAttributes().build());
        event.put(GUARDIAN_PANTHER.get(), GuardianPanther.createAttributes().build());
        event.put(GRAVEKEEPER.get(), Cat.createAttributes().build());
        event.put(FAMILIAR.get(), Cat.createAttributes().build());
        event.put(CHOCOLATE_COW.get(), Cow.createAttributes().build());
        event.put(SCHOLARS_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(GOLDEN_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(ORE_BOAR.get(), Pig.createAttributes().build());
        event.put(TAINTFEEDER.get(), Pig.createAttributes().build());
        event.put(ENDERSTEED.get(), AbstractHorse.createBaseHorseAttributes().build());
        for (EntityType<? extends Wolf> wolf : List.of(SEAWOLF.get(), NETHER_HOUND.get(), LUNAR_WOLF.get())) {
            event.put(wolf, Wolf.createAttributes().build());
        }
        event.put(UNDEAD_HORSE.get(), AbstractHorse.createBaseHorseAttributes().build());
        event.put(UNDEAD_SKELETAL_HORSE.get(), AbstractHorse.createBaseHorseAttributes().build());
        event.put(SHEEDER.get(), Sheeder.createAttributes().build());
    }
}
