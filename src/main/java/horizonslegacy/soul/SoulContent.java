package horizonslegacy.soul;

import horizonslegacy.core.AreaRegister;
import horizonslegacy.core.HorizonsNetwork;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;

/** Souls: the sieve that frees them, the jars that hold them, the machines that use them, and the nightmare. */
public final class SoulContent {
    private static final AreaRegister REGISTER = new AreaRegister();

    // ---- blocks ----

    public static final RegistryObject<Block> SOUL_SIEVE = REGISTER.block("soul_sieve",
            () -> new SoulSieveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.7f, 0.6f).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> INSPIRATRON = REGISTER.bareBlock("inspiratron", () -> new InspiratronBlock(glass()));
    public static final RegistryObject<Block> SOULFORGE = REGISTER.bareBlock("soulforge", () -> new SoulforgeBlock(glass()));
    public static final RegistryObject<Block> SOUL_JAR = REGISTER.bareBlock("soul_jar",
            () -> new SoulJarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3f, 0.6f).lightLevel(state -> 9).sound(SoundType.GLASS)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> SOUL_BEACON = REGISTER.block("soul_beacon",
            () -> new SoulBeaconBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(7f, 4.2f).lightLevel(state -> 15).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));

    static {
        REGISTER.items.register("inspiratron", () -> new InspiratronItem(INSPIRATRON.get(), new Item.Properties()));
        REGISTER.items.register("soulforge", () -> new SoulforgeItem(SOULFORGE.get(), new Item.Properties()));
        REGISTER.items.register("soul_jar", () -> new SoulJarItem(SOUL_JAR.get(), new Item.Properties().stacksTo(1)));
    }

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.7f, 0.6f).sound(SoundType.GLASS).noOcclusion();
    }

    public static final RegistryObject<BlockEntityType<SoulSieveBlockEntity>> SOUL_SIEVE_ENTITY = REGISTER.blockEntity("soul_sieve", SoulSieveBlockEntity::new,
            SOUL_SIEVE);
    public static final RegistryObject<BlockEntityType<InspiratronBlockEntity>> INSPIRATRON_ENTITY = REGISTER.blockEntity("inspiratron",
            InspiratronBlockEntity::new, INSPIRATRON);
    public static final RegistryObject<BlockEntityType<SoulforgeBlockEntity>> SOULFORGE_ENTITY = REGISTER.blockEntity("soulforge", SoulforgeBlockEntity::new,
            SOULFORGE);
    public static final RegistryObject<BlockEntityType<SoulJarBlockEntity>> SOUL_JAR_ENTITY = REGISTER.blockEntity("soul_jar", SoulJarBlockEntity::new, SOUL_JAR);
    public static final RegistryObject<BlockEntityType<SoulBeaconBlockEntity>> SOUL_BEACON_ENTITY = REGISTER.blockEntity("soul_beacon",
            SoulBeaconBlockEntity::new, SOUL_BEACON);

    // ---- creatures ----

    public static final RegistryObject<EntityType<Nightmare>> NIGHTMARE = REGISTER.entity("nightmare",
            () -> EntityType.Builder.of(Nightmare::new, MobCategory.CREATURE).sized(1.3964844f, 1.6f).fireImmune().clientTrackingRange(10));
    public static final RegistryObject<EntityType<LostSoul>> LOST_SOUL = REGISTER.entity("lost_soul",
            () -> EntityType.Builder.of(LostSoul::new, MobCategory.MONSTER).sized(0.9f, 0.9f).clientTrackingRange(8));

    static {
        REGISTER.spawnEgg(NIGHTMARE, 0x3C2310, 0xA500FF);
        REGISTER.spawnEgg(LOST_SOUL, 0x9FD8DC, 0xA500FF);
    }

    // ---- menus ----

    public static final RegistryObject<MenuType<SoulSieveMenu>> SOUL_SIEVE_MENU = REGISTER.menu("soul_sieve",
            SoulSieveMenu::new);
    public static final RegistryObject<MenuType<InspiratronMenu>> INSPIRATRON_MENU = REGISTER.menu("inspiratron",
            InspiratronMenu::new);

    /** Whether a player may go on using the window of a machine. */
    static boolean reaches(Player player, @Nullable BlockEntity machine) {
        return machine != null && !machine.isRemoved() && player.distanceToSqr(machine.getBlockPos().getCenter()) <= 64;
    }

    private SoulContent() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        modBus.addListener(SoulContent::attributes);
    }

    /** The area's messages. */
    public static void packets(HorizonsNetwork.Registrar packets) {
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(NIGHTMARE.get(), AbstractHorse.createBaseHorseAttributes().build());
        event.put(LOST_SOUL.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.FLYING_SPEED, 0.4).build());
    }
}
