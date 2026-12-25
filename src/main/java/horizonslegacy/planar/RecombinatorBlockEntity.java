package horizonslegacy.planar;

import horizonslegacy.core.Effects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.node.AuraNode;

/** The recombinator's work on the node under it, with the aspects of the nodes round it (Thaumic Horizons' TileRecombinator). */
public class RecombinatorBlockEntity extends ShownBlockEntity {
    /** Ticks its arms take to start. */
    public static final int START = 50;
    private static final int REACH = 5;

    private boolean active;
    private int count;

    /** An aspect of the node underneath and one of another node, and what they make together. */
    private record Union(Aspect own, Aspect taken, Aspect made) {
    }

    public RecombinatorBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.RECOMBINATOR_ENTITY.get(), pos, state);
    }

    public boolean active() {
        return active;
    }

    /** Ticks since it began to work; counts down from {@link #START} once it has stopped. */
    public int count() {
        return count;
    }

    private void advance() {
        if (active) {
            count++;
        } else if (count > 0) {
            count = Math.min(count, START) - 1;
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, RecombinatorBlockEntity recombinator) {
        recombinator.advance();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, RecombinatorBlockEntity recombinator) {
        recombinator.advance();
        recombinator.setChanged();
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != recombinator.active) {
            recombinator.active = powered;
            recombinator.changed();
        }
        if (recombinator.active && recombinator.count > START) {
            recombinator.work((ServerLevel) level);
        }
    }

    /** Looks at one place near by; when a node hangs there, it takes from it what goes with an aspect of its own. */
    private void work(ServerLevel level) {
        AuraNode own = ThaumicLegacyApi.nodes().at(level, worldPosition.below());
        if (own == null) {
            return;
        }
        RandomSource random = level.random;
        BlockPos there = worldPosition.below().offset(random.nextInt(REACH) - random.nextInt(REACH), random.nextInt(REACH) - random.nextInt(REACH),
                random.nextInt(REACH) - random.nextInt(REACH));
        AuraNode other = there.equals(worldPosition.below()) ? null : ThaumicLegacyApi.nodes().at(level, there);
        if (other == null || !other.free() || other.lock() > 0) {
            return;
        }
        Union union = pick(own.order(), other.order(), random);
        if (union == null) {
            return;
        }
        own.add(union.made(), 1, 1);
        own.add(union.own(), -1, -1);
        other.add(union.taken(), -1, random.nextInt(3) == 0 ? -1 : 0);
        Effects.nodeBolt(level, Vec3.atCenterOf(there), Vec3.atCenterOf(worldPosition));
    }

    /** One of the unions these aspects can make: of two primal ones if there is any, then with one of its own primal, then with one of theirs. */
    @Nullable
    private static Union pick(List<Aspect> own, List<Aspect> theirs, RandomSource random) {
        for (int round = 0; round < 4; round++) {
            List<Union> found = new ArrayList<>();
            for (Aspect mine : own) {
                for (Aspect taken : theirs) {
                    if ((round > 1 || mine.primal()) && (round == 1 || round == 3 || taken.primal())) {
                        Aspect made = made(mine, taken);
                        if (made != null && found.stream().noneMatch(union -> union.made() == made)) {
                            found.add(new Union(mine, taken, made));
                        }
                    }
                }
            }
            if (!found.isEmpty()) {
                return found.get(random.nextInt(found.size()));
            }
        }
        return null;
    }

    @Nullable
    private static Aspect made(Aspect one, Aspect other) {
        for (Aspect aspect : Aspects.all()) {
            List<Aspect> parts = aspect.components();
            if (parts.size() == 2 && (parts.get(0) == one && parts.get(1) == other || parts.get(0) == other && parts.get(1) == one)) {
                return aspect;
            }
        }
        return null;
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
