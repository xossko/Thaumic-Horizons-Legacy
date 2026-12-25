package horizonslegacy.planar;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.AreaRegister;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.planar.plane.PlaneWorld;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.world.StableDimensions;
import thaumiclegacy.api.world.Taint;

/** Nodes made and changed by hand, the planar vortex with its pocket planes, and what the planes are built of. */
public final class PlanarContent {
    private static final AreaRegister REGISTER = new AreaRegister();
    /** The one dimension that holds every pocket plane, side by side. */
    public static final ResourceKey<Level> POCKET_PLANE = ResourceKey.create(Registries.DIMENSION, HorizonsLegacy.id("pocket_plane"));

    // ---- node machines ----

    public static final RegistryObject<Block> ETHEREAL_SHARD = REGISTER.block("ethereal_shard",
            () -> new EtherealShardBlock(glass(0.7f, 0.6f).lightLevel(state -> 7).noOcclusion()));
    public static final RegistryObject<Block> NODE_MONITOR = REGISTER.block("node_monitor",
            () -> new NodeMonitorBlock(glass(0.7f, 0.6f).lightLevel(state -> 7).noOcclusion()));
    public static final RegistryObject<Block> TRANSDUCTION_AMPLIFIER = REGISTER.block("transduction_amplifier",
            () -> new TransductionAmplifierBlock(stone(0.7f, 0.6f).noOcclusion()));
    public static final RegistryObject<Block> RECOMBINATOR = REGISTER.block("recombinator", () -> new RecombinatorBlock(stone(0.7f, 0.6f).noOcclusion()));
    public static final RegistryObject<Block> VORTEX_ATTENUATOR = REGISTER.block("vortex_attenuator",
            () -> new VortexAttenuatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(10f).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));

    // ---- gateways ----

    public static final RegistryObject<Block> PLANAR_VORTEX = REGISTER.block("planar_vortex",
            () -> new PlanarVortexBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 20000f).lightLevel(state -> 15).noCollission()
                    .noOcclusion().noLootTable().sound(SoundType.WOOL).pushReaction(PushReaction.BLOCK)));
    /** Places a vortex that needs no attenuators. */
    public static final RegistryObject<Item> CREATIVE_PLANAR_VORTEX = REGISTER.items.register("creative_planar_vortex",
            () -> new BlockItem(PLANAR_VORTEX.get(), new Item.Properties().rarity(Rarity.EPIC)) {
                @Override
                public String getDescriptionId() {
                    return getOrCreateDescriptionId();
                }

                @Override
                public void registerBlocks(Map<Block, Item> items, Item item) {
                    // the block's own item stays the plain one
                }
            });
    public static final RegistryObject<Block> KEYSTONE_RECEPTACLE = REGISTER.block("keystone_receptacle",
            () -> new KeystoneReceptacleBlock(stone(2.5f, 1.5f).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> PLANAR_GATEWAY = REGISTER.bareBlock("planar_gateway",
            () -> new PlanarGatewayBlock(stone(2.5f, 1.5f).noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> PLANAR_PORTAL = REGISTER.bareBlock("planar_portal",
            () -> new PlanarPortalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 3600000f).noCollission().noLootTable()
                    .sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK)));
    /** The wall round a pocket plane. */
    public static final RegistryObject<Block> PLANAR_BOUNDARY = REGISTER.block("planar_boundary",
            () -> new PlanarBoundaryBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 36000f).lightLevel(state -> 15).noLootTable()
                    .sound(SoundType.WOOL).isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK)));

    // ---- what planes are built of ----

    public static final Map<CloudBlock.Kind, RegistryObject<Block>> CLOUDS = clouds();
    /** The sixteen crystals by their dye. */
    public static final Map<DyeColor, RegistryObject<Block>> CRYSTALS = crystals();
    public static final RegistryObject<Block> DEEP_CRYSTAL = REGISTER.block("deep_crystal",
            () -> new CrystalBlock(false, crystal(MapColor.COLOR_CYAN).strength(2f).lightLevel(state -> 15)));
    public static final RegistryObject<Block> LUMP_OF_BRAIN = REGISTER.block("lump_of_brain", () -> new Block(flesh(MapColor.COLOR_PINK)));
    public static final RegistryObject<Block> LUMP_OF_FLESH = REGISTER.block("lump_of_flesh", () -> new Block(flesh(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> EYE_CLUSTER = REGISTER.block("eye_cluster", () -> new Block(flesh(MapColor.TERRACOTTA_WHITE)));
    public static final RegistryObject<Block> DUST_BLOCK = REGISTER.block("dust_block",
            () -> new DustBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5f).sound(SoundType.SAND)));
    public static final RegistryObject<Block> BONE_MASS = REGISTER.block("bone_mass",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(2.5f, 1.5f).sound(SoundType.BONE_BLOCK).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> METAL_SPIKE = REGISTER.block("metal_spike",
            () -> new SpikeBlock(spike(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> WOODEN_SPIKE = REGISTER.block("wooden_spike", () -> new SpikeBlock(spike(MapColor.WOOD).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> TOOTH_SPIKE = REGISTER.block("tooth_spike",
            () -> new SpikeBlock(spike(MapColor.SAND).sound(SoundType.BONE_BLOCK).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> PRIMORDIAL_FOSSIL = REGISTER.block("primordial_fossil",
            () -> new PrimordialFossilBlock(stone(10f, 6f).requiresCorrectToolForDrops()));

    private static BlockBehaviour.Properties glass(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(hardness, resistance).sound(SoundType.GLASS);
    }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(hardness, resistance).sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties flesh(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(0.5f, 0.3f).sound(Taint.SOUND);
    }

    private static BlockBehaviour.Properties spike(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(3f, 1.8f).noOcclusion();
    }

    private static BlockBehaviour.Properties crystal(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).sound(SoundType.GLASS).noOcclusion().isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
    }

    private static Map<CloudBlock.Kind, RegistryObject<Block>> clouds() {
        Map<CloudBlock.Kind, RegistryObject<Block>> made = new EnumMap<>(CloudBlock.Kind.class);
        for (CloudBlock.Kind kind : CloudBlock.Kind.values()) {
            made.put(kind, REGISTER.block(kind.id(), () -> new CloudBlock(kind, BlockBehaviour.Properties.of().mapColor(MapColor.WOOL)
                    .strength(-1f, 3600000f).lightLevel(state -> kind.glows ? 15 : 0).sound(SoundType.WOOL).noCollission().noOcclusion().noLootTable()
                    .isValidSpawn((state, level, pos, type) -> false).isViewBlocking((state, level, pos) -> false).pushReaction(PushReaction.BLOCK))));
        }
        return Collections.unmodifiableMap(made);
    }

    private static Map<DyeColor, RegistryObject<Block>> crystals() {
        Map<DyeColor, RegistryObject<Block>> made = new EnumMap<>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            made.put(dye, REGISTER.block(dye.getName() + "_crystal", () -> new CrystalBlock(true, crystal(dye.getMapColor()).strength(1.75f, 0.3f))));
        }
        return Collections.unmodifiableMap(made);
    }

    // ---- block entities ----

    public static final RegistryObject<BlockEntityType<EtherealShardBlockEntity>> ETHEREAL_SHARD_ENTITY = REGISTER.blockEntity("ethereal_shard",
            EtherealShardBlockEntity::new, ETHEREAL_SHARD);
    public static final RegistryObject<BlockEntityType<NodeMonitorBlockEntity>> NODE_MONITOR_ENTITY = REGISTER.blockEntity("node_monitor",
            NodeMonitorBlockEntity::new, NODE_MONITOR);
    public static final RegistryObject<BlockEntityType<TransductionAmplifierBlockEntity>> TRANSDUCTION_AMPLIFIER_ENTITY = REGISTER.blockEntity(
            "transduction_amplifier", TransductionAmplifierBlockEntity::new, TRANSDUCTION_AMPLIFIER);
    public static final RegistryObject<BlockEntityType<RecombinatorBlockEntity>> RECOMBINATOR_ENTITY = REGISTER.blockEntity("recombinator",
            RecombinatorBlockEntity::new, RECOMBINATOR);
    public static final RegistryObject<BlockEntityType<VortexAttenuatorBlockEntity>> VORTEX_ATTENUATOR_ENTITY = REGISTER.blockEntity("vortex_attenuator",
            VortexAttenuatorBlockEntity::new, VORTEX_ATTENUATOR);
    public static final RegistryObject<BlockEntityType<PlanarVortexBlockEntity>> PLANAR_VORTEX_ENTITY = REGISTER.blockEntity("planar_vortex",
            PlanarVortexBlockEntity::new, PLANAR_VORTEX);
    public static final RegistryObject<BlockEntityType<KeystoneReceptacleBlockEntity>> KEYSTONE_RECEPTACLE_ENTITY = REGISTER.blockEntity("keystone_receptacle",
            KeystoneReceptacleBlockEntity::new, KEYSTONE_RECEPTACLE);
    public static final RegistryObject<BlockEntityType<SpikeBlockEntity>> SPIKE_ENTITY = REGISTER.blockEntity("spike", SpikeBlockEntity::new, METAL_SPIKE,
            WOODEN_SPIKE, TOOTH_SPIKE);
    public static final RegistryObject<BlockEntityType<CloudBlockEntity>> CLOUD_ENTITY = REGISTER.blockEntity("cloud", CloudBlockEntity::new,
            CLOUDS.values().<Supplier<Block>>toArray(Supplier[]::new));

    // ---- items ----

    public static final RegistryObject<Item> PLANAR_CONDUIT = item("planar_conduit", new Item.Properties());
    public static final RegistryObject<Item> PLANAR_KEYSTONE = REGISTER.items.register("planar_keystone",
            () -> new PlanarKeystoneItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> VOID_PUTTY = item("void_putty", new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> NODE_OPENER = REGISTER.items.register("node_opener",
            () -> new NodeOpenerItem(new Item.Properties().rarity(Rarity.EPIC)));

    private static RegistryObject<Item> item(String id, Item.Properties properties) {
        return REGISTER.items.register(id, () -> new Item(properties));
    }

    // ---- creatures ----

    public static final RegistryObject<EntityType<MeatSlime>> MEAT_SLIME = slime("meat_slime", MeatSlime::new, 0xC94A4A);
    public static final RegistryObject<EntityType<MercurialSlime>> MERCURIAL_SLIME = slime("mercurial_slime", MercurialSlime::new, 0x99A1AC);
    public static final RegistryObject<EntityType<VoltSlime>> VOLT_SLIME = slime("volt_slime", VoltSlime::new, 0xA5CC50);
    public static final RegistryObject<EntityType<Medslime>> MEDSLIME = slime("medslime", Medslime::new, 0x66BA8A);
    public static final RegistryObject<EntityType<FiniteLightningBolt>> FINITE_LIGHTNING_BOLT = REGISTER.entity("finite_lightning_bolt",
            () -> EntityType.Builder.<FiniteLightningBolt>of(FiniteLightningBolt::new, MobCategory.MISC).noSave().sized(0f, 0f).clientTrackingRange(16)
                    .updateInterval(Integer.MAX_VALUE));

    private static <T extends Slime> RegistryObject<EntityType<T>> slime(String id, EntityType.EntityFactory<T> maker, int shell) {
        RegistryObject<EntityType<T>> made = REGISTER.entity(id,
                () -> EntityType.Builder.of(maker, MobCategory.MONSTER).sized(2.04f, 2.04f).clientTrackingRange(10));
        REGISTER.spawnEgg(made, shell, 0xA500FF);
        return made;
    }

    // ---- sounds ----

    /** The vortex's hum, a loop. */
    public static final RegistryObject<SoundEvent> VORTEX_SOUND = REGISTER.sound("planar_vortex");

    private PlanarContent() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        PlaneWorld.register(modBus);
        modBus.addListener(PlanarContent::attributes);
        modBus.addListener(PlanarContent::setup);
        StableDimensions.add(ResourceKey.create(Registries.LEVEL_STEM, POCKET_PLANE.location()));
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CLOUDS.values().forEach(cloud ->
                ThaumicLegacyApi.wands().registerBlockTrigger(cloud.get(), ((CloudBlock) cloud.get())::gather)));
    }

    /** The area's messages. */
    public static void packets(HorizonsNetwork.Registrar packets) {
        packets.toClient(RainState.class, RainState::write, RainState::read, RainState::receive);
        packets.toClient(VoidBlast.class, VoidBlast::write, VoidBlast::read, VoidBlast::receive);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(MEAT_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(MERCURIAL_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(VOLT_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(MEDSLIME.get(), Monster.createMonsterAttributes().build());
    }
}
