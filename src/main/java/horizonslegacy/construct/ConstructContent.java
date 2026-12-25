package horizonslegacy.construct;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.AreaRegister;
import horizonslegacy.core.HorizonsNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegistryObject;

/** Animated blocks and their golem gear, the two dynamos, alchemite, boats, food and the rest. */
public final class ConstructContent {
    private static final AreaRegister REGISTER = new AreaRegister();

    /** What lets a golem go with a blow. */
    public static final TagKey<Item> GOLEM_BELLS = TagKey.create(Registries.ITEM, HorizonsLegacy.id("golem_bells"));

    // ---- blocks ----

    public static final RegistryObject<Block> ALCHEMITE = REGISTER.block("alchemite",
            () -> new AlchemiteBlock(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(0.7f, 0.6f).lightLevel(state -> 7).sound(SoundType.GRASS)
                    .ignitedByLava().isRedstoneConductor((state, level, pos) -> false)));
    public static final RegistryObject<Block> VIS_DYNAMO = REGISTER.block("vis_dynamo", () -> new VisDynamoBlock(dynamo()));
    public static final RegistryObject<Block> ESSENTIA_DYNAMO = REGISTER.block("essentia_dynamo", () -> new EssentiaDynamoBlock(dynamo()));
    public static final RegistryObject<Block> CHOCOLATE_BLOCK = REGISTER.block("chocolate_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.5f, 0.3f).sound(SoundType.WOOL)));

    private static BlockBehaviour.Properties dynamo() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.7f, 0.6f).lightLevel(state -> 7).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    public static final RegistryObject<BlockEntityType<VisDynamoBlockEntity>> VIS_DYNAMO_ENTITY = REGISTER.blockEntity("vis_dynamo", VisDynamoBlockEntity::new,
            VIS_DYNAMO);
    public static final RegistryObject<BlockEntityType<EssentiaDynamoBlockEntity>> ESSENTIA_DYNAMO_ENTITY = REGISTER.blockEntity("essentia_dynamo",
            EssentiaDynamoBlockEntity::new, ESSENTIA_DYNAMO);

    // ---- items ----

    public static final RegistryObject<Item> INCUBATED_EGG = REGISTER.items.register("incubated_egg",
            () -> new IncubatedEggItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TENEBROUS_EGG = item("tenebrous_egg", new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> GOLDEN_EGG = item("golden_egg", new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> MIRRORED_AMULET = REGISTER.items.register("mirrored_amulet",
            () -> new MirroredAmuletItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CHOCOLATE_BAR = food("chocolate_bar", 1, 2f, false);
    public static final RegistryObject<Item> CHOCOLATE_ICE_CREAM = food("chocolate_ice_cream", 3, 4f, false);
    public static final RegistryObject<Item> CHOCOLATE_MILK_BUCKET = REGISTER.items.register("chocolate_milk_bucket",
            () -> new ChocolateMilkItem(new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));
    public static final RegistryObject<Item> UNIDENTIFIABLE_MEAT = food("unidentifiable_meat", 3, 0.3f, true);
    public static final RegistryObject<Item> COOKED_UNIDENTIFIABLE_MEAT = food("cooked_unidentifiable_meat", 7, 0.7f, true);
    public static final RegistryObject<Item> UNIDENTIFIABLE_MEAT_NUGGET = food("unidentifiable_meat_nugget", 1, 0.1f, true);
    public static final RegistryObject<Item> GOLEM_ANIMATION_POWDER = REGISTER.items.register("golem_animation_powder",
            () -> new GolemPowder(new Item.Properties()));
    public static final RegistryObject<Item> ANIMATED_GOLEM = REGISTER.items.register("animated_golem",
            () -> new AnimatedGolemItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GREATWOOD_BOAT = REGISTER.items.register("greatwood_boat",
            () -> new SwiftBoatItem(ConstructContent.GREATWOOD_BOAT_ENTITY, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> THAUMIUM_BOAT = REGISTER.items.register("thaumium_boat",
            () -> new SwiftBoatItem(ConstructContent.THAUMIUM_BOAT_ENTITY, new Item.Properties().stacksTo(1).fireResistant()));

    private static RegistryObject<Item> item(String id, Item.Properties properties) {
        return REGISTER.items.register(id, () -> new Item(properties));
    }

    /** @param meat whether wolves eat it: Thaumic Horizons left that out of its meat */
    private static RegistryObject<Item> food(String id, int nutrition, float saturation, boolean meat) {
        FoodProperties.Builder food = new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation);
        return item(id, new Item.Properties().food((meat ? food.meat() : food).build()));
    }

    // ---- creatures and vehicles ----

    public static final RegistryObject<EntityType<PrimedAlchemite>> PRIMED_ALCHEMITE = REGISTER.entity("primed_alchemite",
            () -> EntityType.Builder.<PrimedAlchemite>of(PrimedAlchemite::new, MobCategory.MISC).fireImmune().sized(0.98f, 0.98f).clientTrackingRange(10)
                    .updateInterval(10));
    public static final RegistryObject<EntityType<IncubatedEggEntity>> INCUBATED_EGG_ENTITY = REGISTER.entity("incubated_egg",
            () -> EntityType.Builder.<IncubatedEggEntity>of(IncubatedEggEntity::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(4)
                    .updateInterval(10));
    public static final RegistryObject<EntityType<AnimatedGolem>> ANIMATED_GOLEM_ENTITY = REGISTER.entity("animated_golem",
            () -> EntityType.Builder.<AnimatedGolem>of(AnimatedGolem::new, MobCategory.MISC).sized(0.4f, 0.95f).clientTrackingRange(10));
    public static final RegistryObject<EntityType<GreatwoodBoat>> GREATWOOD_BOAT_ENTITY = REGISTER.entity("greatwood_boat",
            () -> EntityType.Builder.<GreatwoodBoat>of(GreatwoodBoat::new, MobCategory.MISC).sized(1.375f, 0.5625f).clientTrackingRange(10));
    public static final RegistryObject<EntityType<ThaumiumBoat>> THAUMIUM_BOAT_ENTITY = REGISTER.entity("thaumium_boat",
            () -> EntityType.Builder.<ThaumiumBoat>of(ThaumiumBoat::new, MobCategory.MISC).sized(1.375f, 0.5625f).fireImmune().clientTrackingRange(10));

    // ---- menus ----

    public static final RegistryObject<MenuType<VisDynamoMenu>> VIS_DYNAMO_MENU = REGISTER.menu("vis_dynamo",
            (window, inventory, opened) -> new VisDynamoMenu(window));

    private ConstructContent() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        modBus.addListener(ConstructContent::attributes);
        modBus.addListener(ConstructContent::setup);
        MinecraftForge.EVENT_BUS.register(MirroredAmuletEvents.class);
        MinecraftForge.EVENT_BUS.register(GolemBodies.class);
    }

    private static void setup(FMLCommonSetupEvent event) {
        GolemBodies.register();
        event.enqueueWork(ConstructDispensers::register);
    }

    /** The area's messages. */
    public static void packets(HorizonsNetwork.Registrar packets) {
        packets.toClient(AlchemiteFlash.class, AlchemiteFlash::write, AlchemiteFlash::read, AlchemiteFlash::receive);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ANIMATED_GOLEM_ENTITY.get(), AnimatedGolem.attributes().build());
    }
}
