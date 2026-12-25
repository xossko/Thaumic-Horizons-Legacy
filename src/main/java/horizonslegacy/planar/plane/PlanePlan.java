package horizonslegacy.planar.plane;

import horizonslegacy.planar.plane.PlaneTraits.Ground;
import horizonslegacy.planar.plane.PlaneTraits.Layer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where everything of a pocket plane goes, worked out from its traits and its seed alone, so that any chunk of it can be built at any
 * time and in any order. Never changes once made; places are counted from the plane's middle, heights are the world's.
 */
final class PlanePlan {
    private static final int LARGEST_CROWD = 100;
    private static final int CAVE_HEIGHT = 16;

    /** A hollow in the land. */
    record Cave(int x, int y, int z, int sizeX, int sizeZ, OctaveNoise noise, double scale, double scaleY, double mean, double spread) {
        /** Whether the hollow is open at this place of its box. */
        boolean open(int atX, int atY, int atZ) {
            double edge = Mth.square((atX + 0.5) / sizeX * 2 - 1) + Mth.square((atY + 0.5) / CAVE_HEIGHT * 2 - 1) + Mth.square((atZ + 0.5) / sizeZ * 2 - 1);
            return noise.at(atX * scale, atY * scaleY, atZ * scale) - mean > (edge - 0.45) * 1.6 * spread;
        }
    }

    /** A lump of something in the rock, two blocks high. */
    record Pocket(int x, int y, int z, int sizeX, int sizeZ, BlockState state) {
    }

    /** The kinds of creatures a plane is made with. */
    enum Kind {
        ANIMAL, SQUID, MERCURIAL_SLIME, MEAT_SLIME, SLIME, TAINTACLE, SPORE_SWARMER
    }

    record Creature(int x, int z, Kind kind) {
    }

    private final PlaneTraits traits;
    private final long seed;
    private final int radius;
    private final int innerRadius;
    private final List<Layer> layers;
    private final OctaveNoise[] hills;
    private final double[] middle;
    private final double scale;
    private final List<Cave> caves = new ArrayList<>();
    private final Map<Long, List<Pocket>> pockets = new HashMap<>();
    private final Map<Long, List<Creature>> creatures = new HashMap<>();
    /** What dresses the caves' floors: the aspect's share is its chance. */
    private final Map<String, Double> dressing = new LinkedHashMap<>();

    PlanePlan(PocketPlane plane) {
        traits = plane.traits();
        seed = plane.seed();
        radius = traits.radius();
        innerRadius = radius - traits.rings().size();
        layers = traits.layers();
        scale = traits.noise() / 25.0;
        RandomSource random = RandomSource.create(seed);
        hills = new OctaveNoise[layers.size()];
        middle = new double[layers.size()];
        for (int i = 0; i < hills.length; i++) {
            hills[i] = new OctaveNoise(random, 3, 9);
            middle[i] = hills[i].at(0, 0, 0);
        }
        for (String aspect : new String[] {"terra", "ignis", "ordo", "aer", "aqua", "perditio", "metallum", "mortuus", "exanimis", "sensus", "lucrum"}) {
            if (traits.has(aspect)) {
                dressing.put(aspect, traits.share(aspect));
            }
        }
        planCaves(random);
        planPockets(random);
        planCreatures(random);
    }

    // ---- the land ----

    /** The distance from the middle that the land, the caves and the plants stay within; the shells and the wall lie outside it. */
    double inside() {
        return innerRadius - 0.5;
    }

    /** The highest block of a layer in this column, before the wall cuts it. */
    int top(int layer, int x, int z) {
        Layer ground = layers.get(layer);
        if (!ground.rough() || scale == 0) {
            return ground.level();
        }
        double height = ground.ground() == Ground.STONE || ground.ground() == Ground.COBBLESTONE ? bedrock(layer, x, z) : relief(layer, x, z);
        return ground.level() + (int) (height * calm(x, z));
    }

    /** How far the hills lift a layer; nothing at the middle, so that the platform lies on the ground. */
    private double relief(int layer, int x, int z) {
        return (hills[layer].at(x * scale, 0, z * scale) - middle[layer]) / 8;
    }

    /** The stone follows the soil above it, but not closely: here and there it breaks through. */
    private double bedrock(int layer, int x, int z) {
        return relief(layer - 1, x, z) * 0.75 + relief(layer, x, z) * 0.25;
    }

    /** 0 where the land has to lie flat, at the platform and before the four gateways, 1 a dozen blocks away from them. */
    private double calm(int x, int z) {
        double nearest = Math.min(Math.hypot(x, z), Math.min(Math.hypot(Math.abs(x) - radius, z), Math.hypot(x, Math.abs(z) - radius)));
        double way = Mth.clamp((nearest - 4) / 10, 0, 1);
        return way * way * (3 - 2 * way);
    }

    /** The layer that lies open in this column. */
    int surfaceLayer(int x, int z) {
        int found = 0;
        for (int i = 1; i < layers.size(); i++) {
            if (top(i, x, z) >= top(found, x, z)) {
                found = i;
            }
        }
        return found;
    }

    /** A number for one place that is the same whenever it is asked for. */
    long luck(int x, int y, int z) {
        long mixed = seed ^ Mth.getSeed(x, y, z);
        mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
        return mixed ^ mixed >>> 31;
    }

    private static long chunk(int x, int z) {
        return PocketPlane.cell(x >> 4, z >> 4);
    }

    private static <T> void file(Map<Long, List<T>> table, int fromX, int fromZ, int toX, int toZ, T thing) {
        for (int chunkX = fromX >> 4; chunkX <= toX >> 4; chunkX++) {
            for (int chunkZ = fromZ >> 4; chunkZ <= toZ >> 4; chunkZ++) {
                table.computeIfAbsent(PocketPlane.cell(chunkX, chunkZ), key -> new ArrayList<>()).add(thing);
            }
        }
    }

    // ---- caves ----

    private void planCaves(RandomSource random) {
        if (traits.noise() == 0) {
            return; // perfectly ordered land has no hollows
        }
        int count = (int) (radius * radius * radius / 10000 * (traits.hollowness() + 0.1));
        for (int i = 0; i < count; i++) {
            int sizeX = random.nextInt(10) + 10;
            int sizeZ = random.nextInt(10) + 10;
            int x = random.nextInt((int) (radius * 1.5)) - (int) (radius * 0.75) - sizeX;
            int y = PocketPlane.CENTRE_Y - random.nextInt((int) (radius * 0.5));
            int z = random.nextInt((int) (radius * 1.5)) - (int) (radius * 0.75) - sizeZ;
            OctaveNoise noise = new OctaveNoise(random, 4, 9);
            double across = traits.noise() / 10.0;
            double up = traits.noise() / 25.0;
            double sum = 0;
            double squares = 0;
            int samples = 0;
            for (int atX = 1; atX < sizeX; atX += 4) {
                for (int atZ = 1; atZ < sizeZ; atZ += 4) {
                    for (int atY = 1; atY < CAVE_HEIGHT; atY += 4) {
                        double value = noise.at(atX * across, atY * up, atZ * across);
                        sum += value;
                        squares += value * value;
                        samples++;
                    }
                }
            }
            double mean = sum / samples;
            caves.add(new Cave(x, y, z, sizeX, sizeZ, noise, across, up, mean, Math.sqrt(Math.max(0, squares / samples - mean * mean))));
        }
    }

    /** The hollows that reach into a chunk. */
    List<Cave> caves(int chunkX, int chunkZ) {
        int x = chunkX << 4;
        int z = chunkZ << 4;
        return caves.stream().filter(cave -> cave.x < x + 16 && cave.x + cave.sizeX > x && cave.z < z + 16 && cave.z + cave.sizeZ > z).toList();
    }

    static int caveHeight() {
        return CAVE_HEIGHT;
    }

    /** What stands on a cave's floor here instead of air; null for nothing. */
    BlockState dressing(RandomSource random) {
        double which = random.nextDouble();
        for (Map.Entry<String, Double> entry : dressing.entrySet()) {
            which -= entry.getValue();
            if (which > 0) {
                continue;
            }
            return switch (entry.getKey()) {
                case "mortuus", "exanimis" -> Blocks.SKELETON_SKULL.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.SkullBlock.ROTATION, random.nextInt(16));
                case "sensus" -> Blocks.LAPIS_BLOCK.defaultBlockState();
                case "lucrum" -> (random.nextBoolean() ? Blocks.GOLD_BLOCK : Blocks.EMERALD_BLOCK).defaultBlockState();
                case "metallum" -> (random.nextBoolean() ? Blocks.GOLD_BLOCK : Blocks.IRON_BLOCK).defaultBlockState();
                default -> PlaneBlocks.cluster(primal(entry.getKey()));
            };
        }
        return null;
    }

    private static int primal(String aspect) {
        return List.of(PlaneBlocks.PRIMALS).indexOf(aspect);
    }

    // ---- pockets ----

    private static final String[] IN_POCKETS = {"terra", "ignis", "ordo", "aer", "aqua", "perditio", "metallum", "vitreus", "spiritus", "praecantatio",
            "auram", "potentia", "arbor", "corpus", "sensus", "perfodio", "instrumentum", "lucrum", "vitium", "venenum", "permutatio", "cognitio", "humanus",
            "fames", "fabrico"};

    private void planPockets(RandomSource random) {
        int whole = 0;
        for (String aspect : IN_POCKETS) {
            whole += traits.amount(aspect);
        }
        int count = radius * radius * radius / 200;
        for (int i = 0; i < count; i++) {
            BlockState state = whole == 0 ? PlaneBlocks.AIR : inPocket(random, random.nextInt(whole));
            int sizeX = random.nextInt(3) + 1;
            int sizeZ = random.nextInt(3) + 1;
            int x = random.nextInt(radius * 2) - radius - sizeX;
            int y = PocketPlane.CENTRE_Y - random.nextInt(radius) - 1;
            int z = random.nextInt(radius * 2) - radius - sizeZ;
            if (x * x + (y - PocketPlane.CENTRE_Y) * (y - PocketPlane.CENTRE_Y) + z * z < (radius + 4) * (radius + 4)) {
                file(pockets, x, z, x + sizeX - 1, z + sizeZ - 1, new Pocket(x, y, z, sizeX, sizeZ, state));
            }
        }
    }

    private BlockState inPocket(RandomSource random, int which) {
        for (String aspect : IN_POCKETS) {
            which -= traits.amount(aspect);
            if (which < 0) {
                return inPocket(random, aspect);
            }
        }
        throw new IllegalStateException();
    }

    private static BlockState inPocket(RandomSource random, String aspect) {
        return switch (aspect) {
            case "ignis" -> random.nextBoolean() ? PlaneBlocks.infusedStone(primal(aspect)) : Blocks.LAVA.defaultBlockState();
            case "metallum" -> random.nextBoolean() ? Blocks.IRON_ORE.defaultBlockState()
                    : random.nextFloat() <= 0.8f ? Blocks.GOLD_ORE.defaultBlockState() : PlaneBlocks.CINNABAR;
            case "praecantatio", "auram" -> PlaneBlocks.infusedStone(random.nextInt(6));
            case "vitreus" -> Blocks.QUARTZ_BLOCK.defaultBlockState();
            case "spiritus" -> Blocks.SOUL_SAND.defaultBlockState();
            case "potentia" -> Blocks.REDSTONE_BLOCK.defaultBlockState();
            case "arbor" -> random.nextBoolean() ? Blocks.OAK_LOG.defaultBlockState() : PlaneBlocks.AMBER;
            case "corpus", "fames" -> PlaneBlocks.FLESH;
            case "sensus" -> Blocks.LAPIS_ORE.defaultBlockState();
            case "perfodio", "instrumentum" -> mined(random);
            case "lucrum" -> riches(random.nextFloat());
            case "vitium" -> PlaneBlocks.TAINT_CRUST;
            case "venenum" -> PlaneBlocks.DEATH;
            case "permutatio" -> PlaneBlocks.CINNABAR;
            case "cognitio" -> random.nextBoolean() ? Blocks.BOOKSHELF.defaultBlockState() : PlaneBlocks.BRAIN;
            case "humanus" -> switch (random.nextInt(3)) {
                case 0 -> Blocks.BOOKSHELF.defaultBlockState();
                case 1 -> PlaneBlocks.BRAIN;
                default -> PlaneBlocks.FLESH;
            };
            case "fabrico" -> Blocks.CRAFTING_TABLE.defaultBlockState();
            default -> PlaneBlocks.infusedStone(primal(aspect));
        };
    }

    private static BlockState mined(RandomSource random) {
        float which = random.nextFloat();
        if (which < 0.4f) {
            return Blocks.IRON_ORE.defaultBlockState();
        }
        if (which < 0.5f) {
            return Blocks.GOLD_ORE.defaultBlockState();
        }
        if (which < 0.6f) {
            return Blocks.DIAMOND_ORE.defaultBlockState();
        }
        if (which < 0.7f) {
            return Blocks.EMERALD_ORE.defaultBlockState();
        }
        if (which < 0.8f) {
            return Blocks.LAPIS_ORE.defaultBlockState();
        }
        int magic = random.nextInt(8);
        return magic == 6 ? PlaneBlocks.CINNABAR : magic == 7 ? PlaneBlocks.AMBER : PlaneBlocks.infusedStone(magic);
    }

    private static BlockState riches(float which) {
        return (which < 0.4f ? Blocks.GOLD_ORE : which < 0.6f ? Blocks.DIAMOND_ORE : which < 0.8f ? Blocks.EMERALD_ORE : Blocks.LAPIS_ORE).defaultBlockState();
    }

    List<Pocket> pockets(int chunkX, int chunkZ) {
        return pockets.getOrDefault(PocketPlane.cell(chunkX, chunkZ), List.of());
    }

    // ---- creatures ----

    private void planCreatures(RandomSource random) {
        double columns = Math.PI * radius * radius;
        Map<Kind, Double> crowds = new EnumMap<>(Kind.class);
        if (traits.life() >= 50 || traits.has("bestia")) {
            crowds.put(Kind.ANIMAL, columns / 100);
        }
        if (traits.has("aqua") && !traits.cold() && (traits.life() > 40 || traits.has("bestia"))) {
            crowds.put(Kind.SQUID, columns / 100);
        }
        if (traits.hasAny("venenum", "permutatio", "metallum", "machina")) {
            crowds.put(Kind.MERCURIAL_SLIME, columns / 100);
        }
        if (traits.hasAny("limus", "corpus", "fames")) {
            crowds.put(Kind.MEAT_SLIME, columns / 100);
        }
        if (traits.has("limus")) {
            crowds.put(Kind.SLIME, columns / 100);
        }
        if (traits.has("vitium")) {
            crowds.put(Kind.TAINTACLE, columns / 200);
            crowds.put(Kind.SPORE_SWARMER, columns / 200);
        }
        double all = crowds.values().stream().mapToDouble(Double::doubleValue).sum();
        double kept = Math.min(1, LARGEST_CROWD / Math.max(1, all));
        crowds.forEach((kind, crowd) -> {
            for (int i = (int) (crowd * kept); i > 0; i--) {
                double way = random.nextDouble() * Math.PI * 2;
                double far = Math.sqrt(random.nextDouble()) * (innerRadius - 4);
                int x = (int) (Math.cos(way) * far);
                int z = (int) (Math.sin(way) * far);
                creatures.computeIfAbsent(chunk(x, z), key -> new ArrayList<>()).add(new Creature(x, z, kind));
            }
        });
    }

    List<Creature> creatures(int chunkX, int chunkZ) {
        return creatures.getOrDefault(PocketPlane.cell(chunkX, chunkZ), List.of());
    }

    void everyCreature(Consumer<Creature> visitor) {
        creatures.values().forEach(list -> list.forEach(visitor));
    }
}
