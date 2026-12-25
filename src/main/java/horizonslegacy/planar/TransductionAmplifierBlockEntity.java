package horizonslegacy.planar;

import horizonslegacy.core.Effects;
import horizonslegacy.core.FacingMachineBlock;
import horizonslegacy.planar.plane.PocketPlanes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.node.AuraNode;
import thaumiclegacy.api.node.EnergizedNode;

/** What a transduction amplifier adds to its energised node, and what comes of several of them (Thaumic Horizons' TileTransductionAmplifier). */
public class TransductionAmplifierBlockEntity extends ShownBlockEntity {
    /** What each amplifier adds to every base aspect. */
    public static final int BOOST = 10;
    /** Ticks its pistons take to go in or out. */
    public static final int STROKE = 50;
    private static final int LOOK_EVERY = 10;
    private static final double SPARKS = 10;
    private static final int LEAK = 8;

    private boolean active;
    private int count;

    public TransductionAmplifierBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.TRANSDUCTION_AMPLIFIER_ENTITY.get(), pos, state);
    }

    public boolean active() {
        return active;
    }

    /** Ticks since it began to work; counts down from {@link #STROKE} once it has stopped. */
    public int count() {
        return count;
    }

    private BlockPos node() {
        return worldPosition.relative(getBlockState().getValue(FacingMachineBlock.FACING).getOpposite());
    }

    private void advance() {
        if (active) {
            count++;
        } else if (count > 0) {
            count = Math.min(count, STROKE) - 1;
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, TransductionAmplifierBlockEntity amplifier) {
        amplifier.advance();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, TransductionAmplifierBlockEntity amplifier) {
        amplifier.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (PocketPlanes.isPocketPlane(level)) {
            // the thin walls of a plane do not bear it
            VoidBlast.at(level, Vec3.atCenterOf(worldPosition), 1);
            level.destroyBlock(worldPosition, true); // after the blast, which would take what it drops
            return;
        }
        BlockPos node = node();
        if (!level.isLoaded(node)) {
            return;
        }
        advance();
        setChanged();
        boolean powered = level.hasNeighborSignal(worldPosition);
        if (powered != active) {
            EnergizedNode energized = ThaumicLegacyApi.nodes().energized(level, node);
            if (energized != null) {
                energized.addToBase(powered ? BOOST : -BOOST);
                active = powered;
                changed();
            } else if (!active || !(level.getBlockEntity(node) instanceof PlanarVortexBlockEntity)) {
                level.destroyBlock(worldPosition, true); // nothing left to work on
                return;
            }
        }
        if (active && count % LOOK_EVERY == 0) {
            work(level, node);
        }
    }

    private void work(ServerLevel level, BlockPos node) {
        if (ThaumicLegacyApi.nodes().at(level, node) != null) {
            takeBack(); // it has turned back into a plain node
            changed();
            return;
        }
        if (count % STROKE != 0 || ThaumicLegacyApi.nodes().energized(level, node) == null) {
            return;
        }
        int working = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(node.relative(side)) instanceof TransductionAmplifierBlockEntity other && other.active && other.node().equals(node)) {
                working++;
            }
        }
        if (working > 1) {
            strike(level);
        }
        if (working > 2 && level.random.nextInt(4) == 0) {
            leak(level);
        }
        if (working > 3) {
            tear(level, node);
        }
    }

    /** Lightning into everything alive near by. */
    private void strike(ServerLevel level) {
        Vec3 from = Vec3.atCenterOf(worldPosition);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(SPARKS), entity -> entity.isAlive() && !entity.isSpectator())) {
            Effects.nodeBolt(level, from, target.position().add(0, target.getBbHeight() / 2, 0));
            target.hurt(level.damageSources().magic(), 4);
        }
    }

    /** A little flux somewhere near by. */
    private void leak(ServerLevel level) {
        RandomSource random = level.random;
        BlockPos at = worldPosition.offset(random.nextInt(2 * LEAK) - LEAK, random.nextInt(2 * LEAK) - LEAK, random.nextInt(2 * LEAK) - LEAK);
        if (level.isLoaded(at) && level.isEmptyBlock(at)) {
            Effects.nodeBolt(level, Vec3.atCenterOf(worldPosition), Vec3.atCenterOf(at));
            level.setBlockAndUpdate(at, ThaumicLegacyApi.world().flux(at.getY() > worldPosition.getY(), 1));
        }
    }

    /** Four together tear the node open. */
    private void tear(ServerLevel level, BlockPos node) {
        EnergizedNode energized = ThaumicLegacyApi.nodes().energized(level, node);
        energized.addToBase(-BOOST);
        AspectList aspects = energized.base();
        if (ThaumicLegacyApi.nodes().removeEnergized(level, node)) {
            level.setBlock(node, PlanarContent.PLANAR_VORTEX.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(node) instanceof PlanarVortexBlockEntity vortex) {
                vortex.open(aspects, false);
            }
        }
    }

    /** Takes its boost off the node, whatever the node has become. */
    void takeBack() {
        if (!active || !(level instanceof ServerLevel here)) {
            return;
        }
        active = false;
        EnergizedNode energized = ThaumicLegacyApi.nodes().energized(here, node());
        if (energized != null) {
            energized.addToBase(-BOOST);
            return;
        }
        AuraNode plain = ThaumicLegacyApi.nodes().at(here, node());
        if (plain != null) {
            for (Aspect aspect : plain.order()) {
                plain.add(aspect, -BOOST, -BOOST);
            }
        }
    }

    @Override
    protected void saveShown(CompoundTag tag) {
        tag.putBoolean("active", active);
        tag.putInt("count", count);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        active = tag.getBoolean("active");
        count = tag.getInt("count");
    }
}
