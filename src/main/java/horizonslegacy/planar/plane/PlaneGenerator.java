package horizonslegacy.planar.plane;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import horizonslegacy.planar.PlanarContent;
import horizonslegacy.planar.plane.PlanePlan.Creature;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import com.mojang.datafixers.util.Pair;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;

/** Makes the land of the pocket planes, a chunk at a time, and nothing between them. */
public final class PlaneGenerator extends ChunkGenerator {
    public static final Codec<PlaneGenerator> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource)).apply(fields, fields.stable(PlaneGenerator::new)));

    /** The world's planes, once its dimension stands. */
    @Nullable
    private volatile PocketPlanes planes;

    public PlaneGenerator(BiomeSource biomes) {
        super(biomes);
    }

    /** Tells the generator which planes there are. Before its first chunk. */
    void bind(PocketPlanes planes) {
        this.planes = planes;
        if (biomeSource instanceof PlaneBiomes biomes) {
            biomes.bind(planes);
        }
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        PocketPlanes known = planes;
        if (known == null) {
            return CompletableFuture.completedFuture(chunk);
        }
        ChunkPos pos = chunk.getPos();
        PocketPlane plane = known.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
        if (plane == null) {
            if (nearMiddle(pos)) {
                known.madeEmpty(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
            }
            return CompletableFuture.completedFuture(chunk);
        }
        int chunkX = pos.x - (plane.centre().getX() >> 4);
        int chunkZ = pos.z - (plane.centre().getZ() >> 4);
        if (!PlaneBuilder.reaches(plane.radius(), chunkX, chunkZ)) {
            return CompletableFuture.completedFuture(chunk);
        }
        return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("pocketPlane", () -> {
            lay(chunk, new PlaneBuilder(plane, chunkX, chunkZ).build());
            return chunk;
        }), executor);
    }

    /** Whether the largest plane in this square of land would reach the chunk. */
    private static boolean nearMiddle(ChunkPos pos) {
        int cells = PocketPlane.SPACING >> 4;
        return PlaneBuilder.reaches(PlaneTraits.LARGEST, Math.floorMod(pos.x + cells / 2, cells) - cells / 2, Math.floorMod(pos.z + cells / 2, cells) - cells / 2);
    }

    private static void lay(ChunkAccess chunk, BlockState[] cells) {
        Set<LevelChunkSection> held = new HashSet<>();
        try {
            for (int index = 0; index < cells.length; index++) {
                BlockState state = cells[index];
                int y = index >> 8;
                if (state == null || y < chunk.getMinBuildHeight() || y >= chunk.getMaxBuildHeight()) {
                    continue;
                }
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                if (held.add(section)) {
                    section.acquire();
                }
                section.setBlockState(index & 15, y & 15, index >> 4 & 15, state, false);
                if (state.getBlock() instanceof EntityBlock && state != PlaneBlocks.CLOUD) {
                    // the block entity itself is made with the finished chunk
                    CompoundTag later = new CompoundTag();
                    later.putString("id", "DUMMY");
                    later.putInt("x", chunk.getPos().getBlockX(index & 15));
                    later.putInt("y", y);
                    later.putInt("z", chunk.getPos().getBlockZ(index >> 4 & 15));
                    chunk.setBlockEntityNbt(later);
                }
            }
        } finally {
            held.forEach(LevelChunkSection::release);
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }

    // ---- creatures ----

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        PocketPlanes known = planes;
        ChunkPos pos = region.getCenter();
        PocketPlane plane = known == null ? null : known.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
        if (plane == null) {
            return;
        }
        BlockPos centre = plane.centre();
        PlanePlan plan = plane.plan();
        for (Creature creature : plan.creatures(pos.x - (centre.getX() >> 4), pos.z - (centre.getZ() >> 4))) {
            int height = plan.top(plan.surfaceLayer(creature.x(), creature.z()), creature.x(), creature.z());
            BlockPos ground = new BlockPos(centre.getX() + creature.x(), height, centre.getZ() + creature.z());
            RandomSource random = RandomSource.create(plan.luck(creature.x(), -2, creature.z()));
            EntityType<?> type = type(creature.kind(), random);
            if (type != null && fits(region, plane, ground, creature.kind())) {
                spawn(region, type, creature.kind() == PlanePlan.Kind.SQUID ? ground : ground.above(), random);
            }
        }
    }

    private static boolean fits(WorldGenRegion region, PocketPlane plane, BlockPos ground, PlanePlan.Kind kind) {
        if (plane.distance(ground.getX(), ground.getY(), ground.getZ()) > plane.plan().inside() - 3) {
            return false;
        }
        if (kind == PlanePlan.Kind.SQUID) {
            return region.getFluidState(ground).is(FluidTags.WATER) && region.getFluidState(ground.below()).is(FluidTags.WATER);
        }
        return region.getBlockState(ground).isFaceSturdy(region, ground, net.minecraft.core.Direction.UP) && region.isEmptyBlock(ground.above(2))
                && region.getBlockState(ground.above()).getCollisionShape(region, ground.above()).isEmpty()
                && !region.getBlockState(ground.above()).is(PlanarContent.PLANAR_VORTEX.get());
    }

    @Nullable
    private static EntityType<?> type(PlanePlan.Kind kind, RandomSource random) {
        return switch (kind) {
            case ANIMAL -> switch (random.nextInt(7)) {
                case 0 -> EntityType.COW;
                case 1 -> EntityType.PIG;
                case 2 -> EntityType.CHICKEN;
                case 3 -> EntityType.SHEEP;
                case 4 -> EntityType.HORSE;
                case 5 -> EntityType.OCELOT;
                default -> EntityType.WOLF;
            };
            case SQUID -> EntityType.SQUID;
            case MERCURIAL_SLIME -> PlanarContent.MERCURIAL_SLIME.get();
            case MEAT_SLIME -> PlanarContent.MEAT_SLIME.get();
            case SLIME -> EntityType.SLIME;
            case TAINTACLE -> ForgeRegistries.ENTITY_TYPES.getValue(LegacyIds.Entities.TAINTACLE);
            case SPORE_SWARMER -> ForgeRegistries.ENTITY_TYPES.getValue(LegacyIds.Entities.TAINT_SPORE_SWARMER);
        };
    }

    private static void spawn(WorldGenRegion region, EntityType<?> type, BlockPos pos, RandomSource random) {
        ServerLevel level = region.getLevel();
        if (!(type.create(level) instanceof Mob mob)) {
            return;
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
        mob.finalizeSpawn(region, region.getCurrentDifficultyAt(pos), MobSpawnType.CHUNK_GENERATION, null, null);
        if (mob.getType().getCategory() != MobCategory.MONSTER) {
            mob.setPersistenceRequired(); // the plane never gets others
        }
        region.addFreshEntityWithPassengers(mob);
    }

    /** Nothing appears in a plane by itself. */
    @Override
    public WeightedRandomList<MobSpawnSettings.SpawnerData> getMobsAt(Holder<Biome> biome, StructureManager structures, MobCategory category, BlockPos pos) {
        return WeightedRandomList.create();
    }

    // ---- what other worlds have and planes do not ----

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, biomeSource, Stream.empty());
    }

    @Override
    public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager structures, ChunkAccess chunk,
            StructureTemplateManager templates) {
    }

    @Nullable
    @Override
    public Pair<BlockPos, Holder<Structure>> findNearestMapStructure(ServerLevel level, HolderSet<Structure> wanted, BlockPos from, int reach, boolean unknownOnly) {
        return null;
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
            GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
    }

    @Override
    public int getGenDepth() {
        return PlaneBuilder.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return PocketPlane.CENTRE_Y;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types kind, LevelHeightAccessor level, RandomState random) {
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        return new NoiseColumn(level.getMinBuildHeight(), new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
    }
}
