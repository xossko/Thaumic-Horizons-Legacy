package horizonslegacy.focus;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.wand.FocusUpgrade;

/** A beam that works on a block until it gives way, on the items lying about at once and on creatures all the while. */
abstract class BreakingFocus extends BeamFocus<BreakingFocus.Work> {
    /** The work on one block. */
    static final class Work {
        @Nullable
        private BlockPos at;
        @Nullable
        private Block block;
        private List<BlockPos> all = List.of();
        private float hardness;
        private float done;
        private long quietUntil;

        private void leave() {
            at = null;
            block = null;
            all = List.of();
            done = 0;
        }
    }

    private final int beamColour;
    private final AspectList creatureCost;

    BreakingFocus(Properties properties, int colour, int beamColour, AspectList cost, AspectList creatureCost) {
        super(properties, colour, cost, false);
        this.beamColour = beamColour;
        this.creatureCost = creatureCost;
    }

    @Override
    Work begin() {
        return new Work();
    }

    // ---- what each focus says ----

    /** How long the block withstands a beam of speed 1; negative for a block the focus can do nothing to. */
    abstract float hardness(Level level, BlockPos pos, BlockState state);

    /** What the beam does in a tick. */
    abstract float speed(int potency);

    /** Whether it does something to the lying items. */
    abstract boolean changes(Level level, ItemStack lying);

    /** Does it to a block, which is paid and allowed. */
    abstract void change(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, ItemStack focus);

    /** Does it to the lying items, which are paid. */
    abstract void change(ServerLevel level, ItemEntity lying);

    /** The harm of one tick, which is paid. */
    abstract void harm(Mob creature, int potency, ItemStack focus);

    /** The particles of the work, so many at a place. */
    abstract void show(Level level, Vec3 at, int count);

    /** The particles over the blocks in work, on a client. */
    abstract void show(Level level, List<BlockPos> blocks);

    /** The particles over a creature in the beam, on a client. */
    abstract void show(Level level, Mob creature, int count);

    /** The sound of the beam at its end; answers the ticks until the next. */
    abstract int hum(Level level, Vec3 at, boolean creature);

    // ---- the work ----

    @Override
    public void heldTick(Level level, Player player, ItemStack wand, ItemStack focus, int ticks) {
        if (decides(level, player) && !canPay(wand, focus, player)) {
            player.stopUsingItem();
            return;
        }
        Work work = progress(player);
        int potency = ThaumicLegacyApi.wands().focusLevel(wand, FocusUpgrade.POTENCY);
        int enlarge = ThaumicLegacyApi.wands().focusLevel(wand, FocusUpgrade.ENLARGE);
        Entity target = pointed(player, entity -> entity instanceof Mob || entity instanceof ItemEntity lying && changes(level, lying.getItem()));
        BlockHitResult block = target == null ? block(player) : null;
        boolean hits = target != null || block != null;
        Vec3 end = end(player, target, block);
        beam(player, end, block, beamColour, 0, false, hits ? 2 + 8 * enlarge : 0, 5);
        if (!level.isClientSide && hits && level.getGameTime() >= work.quietUntil) {
            work.quietUntil = level.getGameTime() + hum(level, end, target instanceof Mob);
        }
        if (block != null) {
            dig(level, player, wand, focus, block.getBlockPos().immutable(), work, speed(potency), enlarge > 0);
            return;
        }
        work.leave();
        if (target instanceof Mob creature) {
            if (ThaumicLegacyApi.wands().spend(wand, player, new AspectList(creatureCost), false, level.isClientSide)) {
                if (level.isClientSide) {
                    show(level, creature, 8);
                } else {
                    harm(creature, potency, focus);
                }
            }
        } else if (target instanceof ItemEntity lying && level instanceof ServerLevel server && pay(level, wand, focus, player)) {
            show(level, lying.position().add(0, 0.5, 0), Math.min(80, 5 * lying.getItem().getCount()));
            change(server, lying);
        }
    }

    private void dig(Level level, Player player, ItemStack wand, ItemStack focus, BlockPos pos, Work work, float speed, boolean wide) {
        BlockState state = level.getBlockState(pos);
        if (!pos.equals(work.at) || !state.is(work.block)) {
            work.leave();
            work.at = pos;
            work.block = state.getBlock();
            work.hardness = resistance(level, pos, state);
            work.all = work.hardness < 0 ? List.of() : reached(level, pos, wide);
            return;
        }
        if (work.hardness < 0) {
            return;
        }
        if (level.isClientSide && work.done > 0) {
            show(level, work.all);
        }
        if (work.done < work.hardness) {
            work.done += speed;
            return;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer worker) {
            for (BlockPos each : work.all) {
                BlockState there = level.getBlockState(each);
                if (resistance(level, each, there) >= 0 && canPay(wand, focus, player) && mayChange(server, worker, each, there)
                        && pay(level, wand, focus, player)) {
                    change(server, worker, each, there, focus);
                }
            }
        }
        work.leave();
    }

    private float resistance(Level level, BlockPos pos, BlockState state) {
        return state.isAir() || !ThaumicLegacyApi.wands().mayRemoveByMagic(level, pos, state) ? -1 : hardness(level, pos, state);
    }

    /** The block, then with Enlarge those round it that give way as well. */
    private List<BlockPos> reached(Level level, BlockPos pos, boolean wide) {
        List<BlockPos> all = new ArrayList<>();
        all.add(pos);
        if (wide) {
            for (BlockPos each : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (!each.equals(pos) && level.isLoaded(each) && resistance(level, each, level.getBlockState(each)) >= 0) {
                    all.add(each.immutable());
                }
            }
        }
        return all;
    }

    @Override
    public void heldStop(Level level, Player player, ItemStack wand, ItemStack focus) {
        forget(player);
    }

    /** Lays items down where a block was. */
    static void drop(Level level, BlockPos pos, ItemStack stack) {
        if (!stack.isEmpty()) {
            ItemEntity lying = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
            lying.setDefaultPickUpDelay();
            level.addFreshEntity(lying);
        }
    }
}
