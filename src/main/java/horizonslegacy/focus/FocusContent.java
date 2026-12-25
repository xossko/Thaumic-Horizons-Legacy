package horizonslegacy.focus;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.AreaRegister;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.focus.lens.Lens;
import horizonslegacy.focus.lens.LensCaseItem;
import horizonslegacy.focus.lens.LensCaseMenu;
import horizonslegacy.focus.lens.LensChange;
import horizonslegacy.focus.lens.LensItem;
import horizonslegacy.focus.lens.LensScan;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.wand.RodGlow;
import thaumiclegacy.api.wand.WandCap;
import thaumiclegacy.api.wand.WandRod;

/** Wand foci, the arcane lenses with their case, and the crystal wand. */
public final class FocusContent {
    private static final AreaRegister REGISTER = new AreaRegister();
    /** The crystal wand's rod and cap in Thaumic Legacy's lists: a wand made once, never a part. */
    public static final String CRYSTALLINE = HorizonsLegacy.MODID + ":crystalline";

    // ---- blocks ----

    /** What the evanescent lens shows in place of the blocks it looks through. */
    public static final RegistryObject<Block> EVANESCENT = REGISTER.bareBlock("evanescent",
            () -> new EvanescentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 3600000f).sound(SoundType.GLASS).noOcclusion().noLootTable()
                    .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> LIGHT_ORB = REGISTER.bareBlock("light_orb", () -> new LightOrbBlock(orb()));
    public static final RegistryObject<Block> SOLAR_LIGHT_ORB = REGISTER.bareBlock("solar_light_orb", () -> new SolarLightOrbBlock(orb()));

    private static BlockBehaviour.Properties orb() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).instabreak().lightLevel(state -> 14).noCollission().noOcclusion().noLootTable()
                .replaceable().sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY);
    }

    public static final RegistryObject<BlockEntityType<LightOrbBlockEntity>> LIGHT_ORB_ENTITY = REGISTER.blockEntity("light_orb", LightOrbBlockEntity::new,
            LIGHT_ORB, SOLAR_LIGHT_ORB);

    // ---- items ----

    public static final RegistryObject<Item> FOCUS_CONTAINMENT = REGISTER.items.register("focus_containment", () -> new ContainmentFocus(focus()));
    public static final RegistryObject<Item> FOCUS_LIQUEFACTION = REGISTER.items.register("focus_liquefaction", () -> new LiquefactionFocus(focus()));
    public static final RegistryObject<Item> FOCUS_DISINTEGRATION = REGISTER.items.register("focus_disintegration", () -> new DisintegrationFocus(focus()));
    public static final RegistryObject<Item> FOCUS_ANIMATION = REGISTER.items.register("focus_animation", () -> new AnimationFocus(focus()));
    public static final RegistryObject<Item> FOCUS_ILLUMINATION = REGISTER.items.register("focus_illumination", () -> new IlluminationFocus(focus()));

    public static final RegistryObject<Item> ILLUMINE_LENS = lens("illumine_lens", Lens.ILLUMINE);
    public static final RegistryObject<Item> ECHO_LENS = lens("echo_lens", Lens.ECHO);
    public static final RegistryObject<Item> KIRLIAN_LENS = lens("kirlian_lens", Lens.KIRLIAN);
    public static final RegistryObject<Item> EVANESCENT_LENS = lens("evanescent_lens", Lens.EVANESCENT);
    public static final RegistryObject<Item> SCHOLARS_LENS = lens("scholars_lens", Lens.SCHOLARS);
    public static final RegistryObject<Item> LENS_CASE = REGISTER.items.register("lens_case",
            () -> new LensCaseItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> INERT_CRYSTAL_WAND = REGISTER.items.register("inert_crystal_wand",
            () -> new Item(new Item.Properties().stacksTo(1)));

    private static Item.Properties focus() {
        return new Item.Properties().stacksTo(1).rarity(Rarity.RARE);
    }

    private static RegistryObject<Item> lens(String id, Lens lens) {
        return REGISTER.items.register(id, () -> new LensItem(lens, new Item.Properties()));
    }

    // ---- menus ----

    public static final RegistryObject<MenuType<LensCaseMenu>> LENS_CASE_MENU = REGISTER.menu("lens_case",
            (window, inventory, opened) -> new LensCaseMenu(window, inventory, opened.readVarInt()));

    private FocusContent() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        FocusUpgrades.register();
        // no workbench asks for the prices of these two, but a wand dissolves into aspects by them: they stay low
        WandRod.register(WandRod.addon(HorizonsLegacy.id("crystalline"), HorizonsLegacy.id("inert_crystal_wand"), 250, false, null, 5, null,
                HorizonsLegacy.id("textures/models/crystal_rod.png")).withGlow(RodGlow.FULL).asHidden().asSealed());
        WandCap.register(WandCap.addon(HorizonsLegacy.id("crystalline"), HorizonsLegacy.id("inert_crystal_wand"), 0.9f, 1, null,
                HorizonsLegacy.id("textures/models/crystal_cap.png")).asHidden());
    }

    /** The crystal wand, full: 250 vis of each primal, to be spent once. */
    public static ItemStack crystallineWand() {
        return ThaumicLegacyApi.wands().create(CRYSTALLINE, CRYSTALLINE, false, true);
    }

    /** The area's messages. */
    public static void packets(HorizonsNetwork.Registrar packets) {
        packets.toClient(FocusEffects.Shown.class, FocusEffects.Shown::write, FocusEffects.Shown::read, FocusEffects.Shown::receive);
        packets.toServer(LensChange.Wanted.class, LensChange.Wanted::write, LensChange.Wanted::read, (player, wanted) -> wanted.receive(player));
        packets.toServer(LensScan.Done.class, LensScan.Done::write, LensScan.Done::read, (player, done) -> done.receive(player));
    }
}
