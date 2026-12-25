package horizonslegacy.construct;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.vis.VisSource;

/**
 * A dynamo: while it runs it is a source of the vis network, with so many centivis of some primals every tick for the relays linked
 * to it. What nobody draws in a tick is gone. Devices next to it get nothing without a relay.
 */
public abstract class DynamoBlockEntity extends BlockEntity implements VisSource, AspectContainer {
    private final DynamoRings rings = new DynamoRings();
    /** The centivis it gives every tick; empty while it stands still. The clients know it. */
    private AspectList output = new AspectList();
    /** What is left of this tick's. */
    private AspectList pool = new AspectList();
    private int ticksLeft;
    private int glow = 0xFFFFFF;

    protected DynamoBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ---- running ----

    /** Before the output of each tick: takes fuel. */
    protected void feed() {
    }

    /** The colour of the light between the rings, from the one it had the tick before. Client. */
    protected abstract int shade(int before);

    /** More for the clients to show while it runs. Client. */
    protected void show() {
    }

    protected final int ticksLeft() {
        return ticksLeft;
    }

    /** Runs with this output for so many ticks from now. */
    protected final void run(AspectList each, int ticks) {
        ticksLeft = ticks;
        if (!output.equals(each)) {
            output = each;
            sync();
        }
        level.blockEntityChanged(worldPosition);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, DynamoBlockEntity dynamo) {
        dynamo.feed();
        if (dynamo.ticksLeft > 0) {
            dynamo.ticksLeft--;
            dynamo.pool = new AspectList(dynamo.output);
            level.blockEntityChanged(pos);
        } else if (dynamo.running()) {
            dynamo.output = new AspectList();
            dynamo.pool = new AspectList();
            dynamo.sync();
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, DynamoBlockEntity dynamo) {
        dynamo.rings.tick(dynamo.running());
        if (dynamo.running()) {
            dynamo.glow = dynamo.shade(dynamo.glow);
        }
        dynamo.show();
    }

    public final boolean running() {
        return !output.isEmpty();
    }

    /** The centivis of each primal it gives a tick. */
    public final AspectList output() {
        return new AspectList(output);
    }

    public final DynamoRings rings() {
        return rings;
    }

    public final int glow() {
        return glow;
    }

    // ---- the vis network and the goggles ----

    @Override
    public int take(Aspect primal, int centivis) {
        int given = Math.min(pool.get(primal), centivis);
        return pool.remove(primal, given) ? given : 0;
    }

    @Override
    public int reach() {
        return 0;
    }

    @Override
    public AspectList shownAspects() {
        return output();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ThaumicLegacyApi.visNetwork().addSource(this);
    }

    @Override
    public void setRemoved() {
        ThaumicLegacyApi.visNetwork().removeSource(this);
        super.setRemoved();
    }

    // ---- saved and sent ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Output", output.save());
        tag.putInt("TicksLeft", ticksLeft);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        output = AspectList.load(tag.getList("Output", Tag.TAG_COMPOUND));
        ticksLeft = tag.getInt("TicksLeft");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Saves it and tells the clients. */
    protected final void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
}
