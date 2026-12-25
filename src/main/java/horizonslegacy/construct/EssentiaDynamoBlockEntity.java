package horizonslegacy.construct;

import horizonslegacy.construct.client.ConstructEffects;
import horizonslegacy.core.Effects;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.essentia.EssentiaHolder;

/** The essentia dynamo: burns one unit of essentia after another, drawn from the jar or tube under it (Thaumic Horizons' TileEssentiaDynamo). */
public class EssentiaDynamoBlockEntity extends DynamoBlockEntity implements EssentiaHolder {
    /** The ticks a unit burns and the centivis it gives in each, shared evenly by the primals the essentia is made of. */
    private static final int BURNS = 21;
    private static final int GIVES = 12;
    private static final int SUCTION = 128;

    @Nullable
    private Aspect burning;

    public EssentiaDynamoBlockEntity(BlockPos pos, BlockState state) {
        super(ConstructContent.ESSENTIA_DYNAMO_ENTITY.get(), pos, state);
    }

    // ---- burning ----

    @Override
    protected void feed() {
        if (ticksLeft() > 0 || !(level.getBlockEntity(worldPosition.below()) instanceof EssentiaHolder store) || !store.connects(Direction.UP)) {
            return;
        }
        Aspect fuel = store.offered(Direction.UP);
        boolean flows = suction(Direction.DOWN) > store.suction(Direction.UP) && suction(Direction.DOWN) >= store.minimumSuction();
        if (fuel != null && flows && store.available(Direction.UP) > 0 && store.take(fuel, 1, Direction.UP) > 0) {
            burn(fuel);
        }
    }

    private void burn(Aspect fuel) {
        List<Aspect> primals = new AspectList().add(fuel, 1).primals().aspects();
        AspectList each = new AspectList();
        primals.forEach(primal -> each.add(primal, GIVES / primals.size()));
        run(each, ticksLeft() + BURNS);
        if (burning != fuel) {
            burning = fuel;
            sync();
        }
    }

    // ---- essentia comes from below only, and none leaves ----

    @Override
    public boolean connects(Direction side) {
        return side == Direction.DOWN;
    }

    /** It pulls while its last unit burns down. */
    @Override
    public int suction(Direction side) {
        return connects(side) && ticksLeft() < BURNS ? SUCTION : 0;
    }

    @Override
    public Aspect wanted(Direction side) {
        return null;
    }

    @Override
    public int minimumSuction() {
        return 0;
    }

    @Override
    public Aspect offered(Direction side) {
        return null;
    }

    @Override
    public int available(Direction side) {
        return 0;
    }

    @Override
    public int take(Aspect aspect, int amount, Direction side) {
        return 0;
    }

    @Override
    public int add(Aspect aspect, int amount, Direction side) {
        if (amount < 1 || suction(side) == 0) {
            return 0;
        }
        burn(aspect);
        return 1;
    }

    // ---- its look ----

    @Override
    protected int shade(int before) {
        return burning == null ? before : burning.colour();
    }

    @Override
    protected void show() {
        if (running() && burning != null) {
            Effects.service().essentiaStream(level, worldPosition, worldPosition.below(), burning.colour(), 2);
            ConstructEffects.leap(worldPosition, burning.colour());
        }
    }

    // ---- saved and sent ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (burning != null) {
            tag.putString("Burning", burning.tag());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        burning = Aspects.fromSave(tag.getString("Burning"));
    }
}
