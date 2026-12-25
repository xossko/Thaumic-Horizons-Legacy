package horizonslegacy.planar.plane;

import horizonslegacy.planar.PlanarContent;
import horizonslegacy.planar.plane.PlanePlan.Cave;
import horizonslegacy.planar.plane.PlanePlan.Pocket;
import horizonslegacy.planar.plane.PlaneTraits.Climate;
import horizonslegacy.planar.plane.PlaneTraits.Ground;
import horizonslegacy.planar.plane.PlaneTraits.Ring;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Builds one chunk of a pocket plane out of its plan, in a table of its own. Used once, on any thread. */
final class PlaneBuilder {
    static final int HEIGHT = 256;

    private final PlaneTraits traits;
    private final PlanePlan plan;
    /** The chunk's place, counted from the plane's middle. */
    private final int chunkX;
    private final int chunkZ;
    private final int radius;
    /** One place in so many of a shell of light holds an orb. */
    private static final int ORB_EVERY = 16;
    private final double inside;
    private final List<PlaneTraits.Layer> layers;
    /** The blocks by height, then z, then x; null is air. */
    private final BlockState[] cells = new BlockState[16 * 16 * HEIGHT];

    PlaneBuilder(PocketPlane plane, int chunkX, int chunkZ) {
        traits = plane.traits();
        plan = plane.plan();
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        radius = traits.radius();
        inside = plan.inside();
        layers = traits.layers();
    }

    /** Whether a chunk, counted from the middle, holds any part of a plane of this size. */
    static boolean reaches(int radius, int chunkX, int chunkZ) {
        int x = Mth.clamp(0, chunkX << 4, (chunkX << 4) + 15);
        int z = Mth.clamp(0, chunkZ << 4, (chunkZ << 4) + 15);
        return x * x + z * z < (radius + 1) * (radius + 1);
    }

    BlockState[] build() {
        int fromX = chunkX << 4;
        int fromZ = chunkZ << 4;
        for (int x = fromX; x < fromX + 16; x++) {
            for (int z = fromZ; z < fromZ + 16; z++) {
                ground(x, z);
            }
        }
        for (Cave cave : plan.caves(chunkX, chunkZ)) {
            hollow(cave);
        }
        for (Pocket pocket : plan.pockets(chunkX, chunkZ)) {
            fill(pocket);
        }
        // lumps reach two blocks past the column they grow from
        for (int x = fromX - 2; x < fromX + 16; x++) {
            for (int z = fromZ - 2; z < fromZ + 16; z++) {
                lump(x, z);
            }
        }
        for (int x = fromX; x < fromX + 16; x++) {
            for (int z = fromZ; z < fromZ + 16; z++) {
                surface(x, z);
            }
        }
        for (int x = fromX; x < fromX + 16; x++) {
            for (int z = fromZ; z < fromZ + 16; z++) {
                shells(x, z);
            }
        }
        platform();
        return cells;
    }

    // ---- the table ----

    private static int index(int x, int y, int z) {
        return y << 8 | (z & 15) << 4 | x & 15;
    }

    private boolean here(int x, int z) {
        return x >> 4 == chunkX && z >> 4 == chunkZ;
    }

    private static double distance(int x, int y, int z) {
        return Math.sqrt(x * x + Mth.square(y - PocketPlane.CENTRE_Y) + z * z);
    }

    @Nullable
    private BlockState get(int x, int y, int z) {
        return cells[index(x, y, z)];
    }

    /** Lays a block if the place is in this chunk and inside the shells. */
    private void set(int x, int y, int z, @Nullable BlockState state) {
        if (y >= 0 && y < HEIGHT && here(x, z) && distance(x, y, z) < inside) {
            cells[index(x, y, z)] = state;
        }
    }

    // ---- the land ----

    private void ground(int x, int z) {
        double reach = inside * inside - x * x - z * z;
        if (reach <= 0) {
            return;
        }
        int half = (int) Math.ceil(Math.sqrt(reach)) - 1;
        int lowest = Math.max(1, PocketPlane.CENTRE_Y - half);
        for (int layer = 0; layer < layers.size(); layer++) {
            BlockState state = PlaneBlocks.of(layers.get(layer).ground());
            int top = Math.min(plan.top(layer, x, z), PocketPlane.CENTRE_Y + half);
            for (int y = lowest; y <= top; y++) {
                cells[index(x, y, z)] = state;
            }
        }
    }

    private void hollow(Cave cave) {
        for (int x = Math.max(cave.x(), chunkX << 4); x < Math.min(cave.x() + cave.sizeX(), (chunkX << 4) + 16); x++) {
            for (int z = Math.max(cave.z(), chunkZ << 4); z < Math.min(cave.z() + cave.sizeZ(), (chunkZ << 4) + 16); z++) {
                for (int up = 0; up < PlanePlan.caveHeight(); up++) {
                    int y = cave.y() + up;
                    BlockState before = y < HEIGHT ? get(x, y, z) : null;
                    if (before == null || before == PlaneBlocks.WATER || !cave.open(x - cave.x(), up, z - cave.z())) {
                        continue;
                    }
                    BlockState dress = null;
                    if (get(x, y - 1, z) != null) {
                        RandomSource random = RandomSource.create(plan.luck(x, y, z));
                        if (random.nextInt(50) == 0) {
                            dress = plan.dressing(random);
                        }
                    }
                    cells[index(x, y, z)] = dress;
                }
            }
        }
    }

    private void fill(Pocket pocket) {
        for (int x = pocket.x(); x < pocket.x() + pocket.sizeX(); x++) {
            for (int z = pocket.z(); z < pocket.z() + pocket.sizeZ(); z++) {
                if (!here(x, z)) {
                    continue;
                }
                int low = pocket.y() + (int) (plan.luck(x, pocket.y(), z) & 1);
                for (int y = Math.max(1, low); y < low + 2; y++) {
                    BlockState before = get(x, y, z);
                    if (before != null && before != PlaneBlocks.WATER) {
                        cells[index(x, y, z)] = pocket.state().isAir() ? null : pocket.state();
                    }
                }
            }
        }
    }

    // ---- what grows and stands on it ----

    /** Where the flesh lies open, brains grow out of it. */
    private void lump(int x, int z) {
        if (!traits.has("corpus")) {
            return;
        }
        RandomSource random = RandomSource.create(plan.luck(x, -1, z));
        if (random.nextInt(300) != 0) {
            return;
        }
        int layer = plan.surfaceLayer(x, z);
        if (layers.get(layer).ground() != Ground.FLESH) {
            return;
        }
        int y = plan.top(layer, x, z);
        boolean along = random.nextBoolean();
        for (int atX = 0; atX < (along ? 3 : 2); atX++) {
            for (int atZ = 0; atZ < (along ? 2 : 3); atZ++) {
                set(x + atX, y, z + atZ, PlaneBlocks.BRAIN);
                set(x + atX, y + 1, z + atZ, PlaneBlocks.BRAIN);
            }
        }
    }

    private void surface(int x, int z) {
        int layer = plan.surfaceLayer(x, z);
        PlaneTraits.Layer ground = layers.get(layer);
        int y = plan.top(layer, x, z);
        BlockState bare = PlaneBlocks.of(ground.ground());
        if (distance(x, y + 1, z) >= inside || get(x, y, z) != bare || get(x, y + 1, z) != null) {
            return; // the vault cuts the land here, or a hollow has opened it
        }
        RandomSource random = RandomSource.create(plan.luck(x, 0, z));
        switch (ground.ground()) {
            case WATER -> water(random, x, y, z);
            case DIRT -> soil(random, x, y, z);
            case SAND -> sand(random, x, y, z);
            default -> {
            }
        }
        if (ground.ground() == Ground.WATER) {
            return;
        }
        if (traits.has("alienis") && random.nextInt(200) == 0) {
            set(x, y, z, PlaneBlocks.TILE);
            for (int up = 1; up <= 3; up++) {
                set(x, y + up, z, PlaneBlocks.TOTEM);
            }
            return;
        }
        if (traits.has("fabrico") && random.nextInt(200) == 0) {
            set(x, y + 1, z, PlaneBlocks.PEDESTAL);
            return;
        }
        if (get(x, y + 1, z) != null) {
            return;
        }
        if (traits.has("vitium") && random.nextInt(100) == 0) {
            set(x, y + 1, z, PlaneBlocks.TAINT_FIBRES);
        } else if (ground.living() && traits.cold()) {
            set(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 2));
            if (get(x, y, z) == Blocks.GRASS_BLOCK.defaultBlockState()) {
                set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.SnowyDirtBlock.SNOWY, true));
            }
        }
    }

    private void water(RandomSource random, int x, int y, int z) {
        if (traits.cold()) {
            set(x, y, z, Blocks.ICE.defaultBlockState());
        } else if (traits.life() > 0 && random.nextInt(100) == 0) {
            set(x, y + 1, z, Blocks.LILY_PAD.defaultBlockState());
        }
    }

    private void soil(RandomSource random, int x, int y, int z) {
        int life = traits.life();
        if (life == 0) {
            return;
        }
        set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
        if (life < 10) {
            return;
        }
        if ((life >= 20 || traits.hasAny("messis", "meto")) && random.nextInt(50) == 0) {
            crop(random, x, y, z);
        } else if ((life >= 15 || traits.has("arbor")) && random.nextInt(50) == 0) {
            sapling(random, x, y, z);
        } else if (random.nextInt(20) == 0) {
            int kind = random.nextInt(18);
            set(x, y + 1, z, kind < 16 ? PlaneBlocks.flower(random) : (kind == 16 ? Blocks.FERN : Blocks.GRASS).defaultBlockState());
        }
    }

    private void crop(RandomSource random, int x, int y, int z) {
        switch (random.nextInt(11)) {
            case 0 -> field(x, y, z, Blocks.CARROTS);
            case 1 -> field(x, y, z, Blocks.POTATOES);
            case 2 -> field(x, y, z, Blocks.WHEAT);
            case 3 -> set(x, y + 1, z, Blocks.MELON.defaultBlockState());
            case 4 -> set(x, y + 1, z, Blocks.PUMPKIN.defaultBlockState());
            case 5 -> set(x, y + 1, z, Blocks.SUGAR_CANE.defaultBlockState());
            case 6 -> mushroom(x, y, z, Blocks.RED_MUSHROOM);
            case 7 -> mushroom(x, y, z, Blocks.BROWN_MUSHROOM);
            case 8 -> set(x, y + 1, z, PlaneBlocks.SHIMMERLEAF);
            case 9 -> set(x, y + 1, z, PlaneBlocks.VISHROOM);
            default -> field(x, y, z, Blocks.BEETROOTS);
        }
    }

    private void field(int x, int y, int z, Block crop) {
        set(x, y, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        set(x, y + 1, z, crop.defaultBlockState());
    }

    private void mushroom(int x, int y, int z, Block mushroom) {
        set(x, y, z, Blocks.MYCELIUM.defaultBlockState());
        set(x, y + 1, z, mushroom.defaultBlockState());
    }

    private void sapling(RandomSource random, int x, int y, int z) {
        int kind = random.nextInt(10);
        if (kind < 6 || kind > 7) {
            set(x, y + 1, z, PlaneBlocks.sapling(kind < 6 ? kind : kind - 2));
        } else if (kind == 6 && (traits.climate() == Climate.MAGICAL || traits.amount("praecantatio") > 10 || traits.amount("auram") > 5)
                && random.nextInt(4) == 0) {
            set(x, y + 1, z, PlaneBlocks.SILVERWOOD);
        } else if (kind < 8 && random.nextInt(3) == 0) {
            set(x, y + 1, z, PlaneBlocks.GREATWOOD);
        }
    }

    private void sand(RandomSource random, int x, int y, int z) {
        if (traits.life() <= 10) {
            return;
        }
        if (traits.life() >= 20 && random.nextInt(100) == 0) {
            set(x, y + 1, z, PlaneBlocks.CINDERPEARL);
        } else if (random.nextInt(50) == 0 && free(x + 1, y, z) && free(x - 1, y, z) && free(x, y, z + 1) && free(x, y, z - 1)) {
            set(x, y + 1, z, Blocks.CACTUS.defaultBlockState());
        }
    }

    /** Whether the land beside a cactus is no higher than the one it stands on. */
    private boolean free(int x, int y, int z) {
        return plan.top(plan.surfaceLayer(x, z), x, z) <= y;
    }

    // ---- the vault ----

    private void shells(int x, int z) {
        List<Ring> rings = traits.rings();
        for (int y = PocketPlane.CENTRE_Y - radius; y <= PocketPlane.CENTRE_Y + radius; y++) {
            int depth = radius - (int) Math.floor(distance(x, y, z) + 0.5);
            if (depth == 0) {
                cells[index(x, y, z)] = PlaneBlocks.BOUNDARY;
            } else if (depth > 0 && depth <= rings.size()) {
                Ring ring = rings.get(depth - 1);
                // the orbs hang apart like stars: their light meets all the same
                cells[index(x, y, z)] = ring == Ring.LIGHT && Math.floorMod(plan.luck(x, y, z), ORB_EVERY) != 0 ? null : PlaneBlocks.of(ring);
            }
        }
    }

    /** The five by five platform, the room over it and the vortex. */
    private void platform() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                set(x, PocketPlane.CENTRE_Y, z, PlaneBlocks.FLOOR);
                set(x, PocketPlane.CENTRE_Y + 1, z, null);
                set(x, PocketPlane.CENTRE_Y + 2, z, null);
            }
        }
        set(0, PocketPlane.CENTRE_Y + 1, 0, PlanarContent.PLANAR_VORTEX.get().defaultBlockState());
    }
}
