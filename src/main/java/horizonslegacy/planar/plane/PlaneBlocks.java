package horizonslegacy.planar.plane;

import horizonslegacy.focus.FocusContent;
import horizonslegacy.focus.LightOrbBlock;
import horizonslegacy.planar.CloudBlock;
import horizonslegacy.planar.PlanarContent;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;

/** The blocks pocket planes are built of. Loaded with the first plane, when every block is registered. */
final class PlaneBlocks {
    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static final BlockState WATER = Blocks.WATER.defaultBlockState();
    static final BlockState BOUNDARY = PlanarContent.PLANAR_BOUNDARY.get().defaultBlockState();
    static final BlockState FLOOR = legacy(LegacyIds.Blocks.ARCANE_STONE);
    static final BlockState ANCIENT_STONE = legacy(LegacyIds.Blocks.ANCIENT_STONE);
    static final BlockState TAINTED_SOIL = legacy(LegacyIds.Blocks.TAINTED_SOIL);
    static final BlockState TAINT_CRUST = legacy(LegacyIds.Blocks.TAINT_CRUST);
    static final BlockState TAINT_FIBRES = legacy(LegacyIds.Blocks.TAINT_FIBRES);
    static final BlockState FLESH = legacy(LegacyIds.Blocks.FLESH_BLOCK);
    static final BlockState CINNABAR = legacy(LegacyIds.Blocks.CINNABAR_ORE);
    static final BlockState AMBER = legacy(LegacyIds.Blocks.AMBER_ORE);
    static final BlockState DEATH = legacy(LegacyIds.Blocks.LIQUID_DEATH);
    static final BlockState TILE = legacy(LegacyIds.Blocks.OBSIDIAN_TILE);
    static final BlockState TOTEM = legacy(LegacyIds.Blocks.OBSIDIAN_TOTEM);
    static final BlockState PEDESTAL = legacy(LegacyIds.Blocks.PEDESTAL);
    static final BlockState SHIMMERLEAF = legacy(LegacyIds.Blocks.SHIMMERLEAF);
    static final BlockState CINDERPEARL = legacy(LegacyIds.Blocks.CINDERPEARL);
    static final BlockState VISHROOM = legacy(LegacyIds.Blocks.VISHROOM);
    static final BlockState GREATWOOD = legacy(LegacyIds.Blocks.GREATWOOD_SAPLING);
    static final BlockState SILVERWOOD = legacy(LegacyIds.Blocks.SILVERWOOD_SAPLING);
    static final BlockState ORB = FocusContent.LIGHT_ORB.get().defaultBlockState().setValue(LightOrbBlock.COLOR, DyeColor.YELLOW);
    static final BlockState CLOUD = PlanarContent.CLOUDS.get(CloudBlock.Kind.PLAIN).get().defaultBlockState().setValue(CloudBlock.VAULT, true);
    static final BlockState BRAIN = PlanarContent.LUMP_OF_BRAIN.get().defaultBlockState();

    /** Infused stone and crystal clusters in the order of the six primal aspects of {@link #PRIMALS}. */
    static final String[] PRIMALS = {"aer", "ignis", "aqua", "terra", "ordo", "perditio"};
    private static final BlockState[] INFUSED = {legacy(LegacyIds.Blocks.INFUSED_STONE_AIR), legacy(LegacyIds.Blocks.INFUSED_STONE_FIRE),
            legacy(LegacyIds.Blocks.INFUSED_STONE_WATER), legacy(LegacyIds.Blocks.INFUSED_STONE_EARTH), legacy(LegacyIds.Blocks.INFUSED_STONE_ORDER),
            legacy(LegacyIds.Blocks.INFUSED_STONE_ENTROPY)};
    private static final BlockState[] CLUSTERS = {standing(LegacyIds.Blocks.CRYSTAL_AIR), standing(LegacyIds.Blocks.CRYSTAL_FIRE),
            standing(LegacyIds.Blocks.CRYSTAL_WATER), standing(LegacyIds.Blocks.CRYSTAL_EARTH), standing(LegacyIds.Blocks.CRYSTAL_ORDER),
            standing(LegacyIds.Blocks.CRYSTAL_ENTROPY)};
    private static final BlockState[] SAPLINGS = {Blocks.OAK_SAPLING.defaultBlockState(), Blocks.SPRUCE_SAPLING.defaultBlockState(),
            Blocks.BIRCH_SAPLING.defaultBlockState(), Blocks.JUNGLE_SAPLING.defaultBlockState(), Blocks.ACACIA_SAPLING.defaultBlockState(),
            Blocks.DARK_OAK_SAPLING.defaultBlockState(), Blocks.CHERRY_SAPLING.defaultBlockState(),
            // as set by hand: a younger one drops nothing
            Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.AGE, MangrovePropaguleBlock.MAX_AGE)};
    private static final BlockState[] FLOWERS = {Blocks.POPPY.defaultBlockState(), Blocks.BLUE_ORCHID.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(),
            Blocks.AZURE_BLUET.defaultBlockState(), Blocks.RED_TULIP.defaultBlockState(), Blocks.ORANGE_TULIP.defaultBlockState(),
            Blocks.WHITE_TULIP.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState()};

    private PlaneBlocks() {
    }

    private static BlockState legacy(ResourceLocation id) {
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        if (block == null || block == Blocks.AIR) {
            throw new IllegalStateException("Thaumic Legacy has no block " + id);
        }
        return block.defaultBlockState();
    }

    /** A block that points somewhere, pointing up. */
    private static BlockState standing(ResourceLocation id) {
        BlockState state = legacy(id);
        return state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, Direction.UP) : state;
    }

    static BlockState infusedStone(int primal) {
        return INFUSED[primal];
    }

    static BlockState cluster(int primal) {
        return CLUSTERS[primal];
    }

    static BlockState sapling(int kind) {
        return SAPLINGS[kind];
    }

    static BlockState flower(RandomSource random) {
        return FLOWERS[random.nextInt(FLOWERS.length)];
    }

    static BlockState of(PlaneTraits.Ground ground) {
        return switch (ground) {
            case PACKED_ICE -> Blocks.PACKED_ICE.defaultBlockState();
            case WATER -> WATER;
            case TAINTED_SOIL -> TAINTED_SOIL;
            case WOOL -> Blocks.WHITE_WOOL.defaultBlockState();
            case FLESH -> FLESH;
            case SAND -> Blocks.SAND.defaultBlockState();
            case DIRT -> Blocks.DIRT.defaultBlockState();
            case STONE -> Blocks.STONE.defaultBlockState();
            case COBBLESTONE -> Blocks.COBBLESTONE.defaultBlockState();
            case NETHERRACK -> Blocks.NETHERRACK.defaultBlockState();
            case OBSIDIAN -> Blocks.OBSIDIAN.defaultBlockState();
            case DUST -> PlanarContent.DUST_BLOCK.get().defaultBlockState();
        };
    }

    static BlockState of(PlaneTraits.Ring ring) {
        return switch (ring) {
            case ANCIENT_STONE -> ANCIENT_STONE;
            case OBSIDIAN -> Blocks.OBSIDIAN.defaultBlockState();
            case GLASS -> Blocks.GLASS.defaultBlockState();
            case PACKED_ICE -> Blocks.PACKED_ICE.defaultBlockState();
            case LIGHT -> ORB;
            case CLOUD -> CLOUD;
        };
    }
}
