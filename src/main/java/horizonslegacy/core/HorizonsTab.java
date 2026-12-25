package horizonslegacy.core;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.focus.FocusContent;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The mod's creative tab, in Thaumic Horizons' order. An item of the mod that this list leaves out comes after the others. */
public final class HorizonsTab {
    private static final List<String> ORDER = List.of(
            "ethereal_shard", "alchemite", "vis_dynamo", "essentia_dynamo", "node_monitor", "soul_sieve", "inspiratron", "soulforge", "soul_jar",
            "seroconverter", "soul_beacon", "modified_runic_matrix", "chocolate_block", "transduction_amplifier", "recombinator", "vortex_attenuator",
            "planar_vortex", "creative_planar_vortex", "planar_boundary", "cloud", "plasma_cloud", "thundercloud", "acid_cloud", "alloy_cloud",
            "tumorous_cloud", "vis_cloud", "glyph_cloud", "spore_cloud", "animus_cloud", "lump_of_brain", "dust_block", "eye_cluster", "bone_mass",
            "lump_of_flesh", "metal_spike", "wooden_spike", "tooth_spike", "white_crystal", "orange_crystal", "magenta_crystal", "light_blue_crystal",
            "yellow_crystal", "lime_crystal", "pink_crystal", "gray_crystal", "light_gray_crystal", "cyan_crystal", "purple_crystal", "blue_crystal",
            "brown_crystal", "green_crystal", "red_crystal", "black_crystal", "deep_crystal", "primordial_fossil", "keystone_receptacle",
            "incubated_egg", "illumine_lens", "echo_lens", "kirlian_lens", "evanescent_lens", "scholars_lens", "lens_case", "focus_containment",
            "focus_liquefaction", "focus_disintegration", "focus_animation", "focus_illumination", "mirrored_amulet", "warded_syringe",
            "blood_syringe", "blood_phial", "injector", "corpse_effigy", "nutrient_mix", "chocolate_bar", "chocolate_ice_cream",
            "chocolate_milk_bucket", "tenebrous_egg", "golden_egg", "creature_infusion_quicksilver_limbs", "creature_infusion_thaumium_claws",
            "creature_infusion_awakened_blood", "creature_infusion_diamondflesh", "creature_infusion_enderheart", "creature_infusion_shock_skin",
            "creature_infusion_instilled_loyalty", "creature_infusion_runic_hide", "creature_infusion_eldritch_fangs",
            "creature_infusion_portability", "self_infusion_quicksilver_limbs", "self_infusion_morphic_fingers", "self_infusion_awakened_blood",
            "self_infusion_diamondflesh", "self_infusion_silverwood_heart", "self_infusion_synthskin", "self_infusion_amphibious_breath",
            "self_infusion_warped_tumor", "self_infusion_spider_climb", "self_infusion_chameleon_skin", "suicide_injection", "golem_animation_powder",
            "greatwood_boat", "thaumium_boat", "planar_conduit", "planar_keystone", "void_putty", "inert_crystal_wand",
            "unidentifiable_meat", "cooked_unidentifiable_meat", "unidentifiable_meat_nugget", "node_opener", "chromatic_sheep_spawn_egg",
            "self_shearing_sheep_spawn_egg", "guardian_panther_spawn_egg", "gravekeeper_spawn_egg", "familiar_spawn_egg", "chocolate_cow_spawn_egg",
            "scholars_chicken_spawn_egg", "golden_chicken_spawn_egg", "ore_boar_spawn_egg", "taintfeeder_spawn_egg", "endersteed_spawn_egg",
            "seawolf_spawn_egg", "nether_hound_spawn_egg", "lunar_wolf_spawn_egg", "undead_horse_spawn_egg", "undead_skeletal_horse_spawn_egg",
            "nightmare_spawn_egg", "meat_slime_spawn_egg", "mercurial_slime_spawn_egg", "volt_slime_spawn_egg", "medslime_spawn_egg",
            "sheeder_spawn_egg", "lost_soul_spawn_egg");
    /** Made by the world only, with data a plain stack lacks: Thaumic Horizons kept them out of its tab too. */
    private static final Set<String> HIDDEN = Set.of("injection", "blast_phial", "blood_sample", "animated_golem");

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HorizonsLegacy.MODID);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.horizonslegacy"))
            .icon(HorizonsTab::icon)
            .displayItems((parameters, output) -> fill(output))
            .build());

    private HorizonsTab() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }

    /** The whole vat, a picture with no item of its own: the model of the matrix that makes one has it behind a number. */
    private static ItemStack icon() {
        ItemStack stack = new ItemStack(item("modified_runic_matrix"));
        stack.getOrCreateTag().putInt("CustomModelData", 1);
        return stack;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(HorizonsLegacy.id(id));
        return item == null ? Items.AIR : item;
    }

    private static void fill(CreativeModeTab.Output output) {
        Set<Item> shown = new LinkedHashSet<>();
        ORDER.forEach(id -> shown.add(item(id)));
        shown.remove(Items.AIR);
        for (var entry : ForgeRegistries.ITEMS.getEntries()) {
            ResourceLocation id = entry.getKey().location();
            if (id.getNamespace().equals(HorizonsLegacy.MODID) && !HIDDEN.contains(id.getPath())) {
                shown.add(entry.getValue());
            }
        }
        for (Item item : shown) {
            if (item instanceof TabStacks own) {
                own.addTabStacks(output::accept);
            } else {
                output.accept(item);
            }
            if (item == FocusContent.INERT_CRYSTAL_WAND.get()) {
                output.accept(FocusContent.crystallineWand());
            }
        }
    }
}
