package horizonslegacy.focus;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.FocusUpgrade;

/**
 * The focus that melts what it looks at (Thaumic Horizons' ItemFocusLiquefaction): stone to lava, ice to water, grass to dirt, plants and
 * snow away, whatever a furnace takes to what it makes of it, and the rest to fire if it burns.
 */
public class LiquefactionFocus extends BreakingFocus {
    private static final int BEAM = 0xFF4444;
    /** The chance that a rank of Nuggets leaves a nugget. */
    private static final float NUGGET = 0.45f;
    /** Sure to turn any ore, gold and cinnabar too, whose chance is nine tenths. */
    private static final float SURELY = 2f;

    public LiquefactionFocus(Properties properties) {
        super(properties, 0xFF0000, BEAM, new AspectList().add(Aspects.get("ignis"), 40), new AspectList().add(Aspects.get("ignis"), 15));
    }

    @Override
    public List<FocusUpgrade> upgradesAt(ItemStack focus, int rank) {
        return rank == 3 ? List.of(FocusUpgrade.FRUGAL, FocusUpgrade.POTENCY, FocusUpgrade.ENLARGE) : List.of(FocusUpgrade.FRUGAL, FocusUpgrade.POTENCY);
    }

    @Override
    float hardness(Level level, BlockPos pos, BlockState state) {
        Melting melting = Melting.of(state);
        if (melting == Melting.LAVA) {
            return 20f;
        }
        if (melting != Melting.NOTHING || state.isFlammable(level, pos, Direction.UP)) {
            return 0.25f;
        }
        return Melting.smelted(level, new ItemStack(state.getBlock())).isEmpty() ? -1f : 2f;
    }

    @Override
    float speed(int potency) {
        return 0.15f + potency * 0.05f;
    }

    @Override
    boolean changes(Level level, ItemStack lying) {
        return !Melting.smelted(level, lying).isEmpty();
    }

    @Override
    void change(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, ItemStack focus) {
        // melting first: a furnace makes smooth stone of stone, this makes lava
        if (Melting.of(state).apply(level, pos, player)) {
            return;
        }
        ItemStack block = new ItemStack(state.getBlock());
        ItemStack made = Melting.smelted(level, block);
        if (made.isEmpty()) {
            Melting.burn(level, pos);
            return;
        }
        if (rank(focus, FocusUpgrades.PURITY) > 0) {
            ItemStack cluster = ThaumicLegacyApi.gear().nativeCluster(block, SURELY, level.random);
            ItemStack pure = cluster.is(block.getItem()) ? ItemStack.EMPTY : Melting.smelted(level, cluster);
            made = pure.isEmpty() ? made : pure;
        }
        ItemStack nugget = ThaumicLegacyApi.gear().smeltingBonus(block);
        if (!nugget.isEmpty()) {
            int nuggets = 0;
            for (int i = rank(focus, FocusUpgrades.NUGGETS); i > 0; i--) {
                nuggets += level.random.nextFloat() < NUGGET ? 1 : 0;
            }
            drop(level, pos, nugget.copyWithCount(nuggets));
        }
        if (made.getItem() instanceof BlockItem item) {
            level.setBlockAndUpdate(pos, item.getBlock().defaultBlockState());
            made = made.copyWithCount(made.getCount() - 1);
        } else {
            level.removeBlock(pos, false);
        }
        drop(level, pos, made);
    }

    /** The whole stack smelts for the price of one. */
    @Override
    void change(ServerLevel level, ItemEntity lying) {
        List<ItemStack> made = smelted(level, lying.getItem());
        lying.setItem(made.get(0));
        for (ItemStack more : made.subList(1, made.size())) {
            ItemEntity beside = new ItemEntity(level, lying.getX(), lying.getY(), lying.getZ(), more);
            beside.setDefaultPickUpDelay();
            level.addFreshEntity(beside);
        }
    }

    private static List<ItemStack> smelted(Level level, ItemStack raw) {
        ItemStack one = Melting.smelted(level, raw);
        List<ItemStack> made = new ArrayList<>();
        for (int left = one.getCount() * raw.getCount(); left > 0; left -= one.getMaxStackSize()) {
            made.add(one.copyWithCount(Math.min(left, one.getMaxStackSize())));
        }
        return made;
    }

    @Override
    void harm(Mob creature, int potency, ItemStack focus) {
        creature.hurt(creature.damageSources().inFire(), 1f + 0.5f * potency);
    }

    @Override
    void show(Level level, Vec3 at, int count) {
        FocusEffects.flames(level, at, count);
    }

    @Override
    void show(Level level, List<BlockPos> blocks) {
        FocusEffects.melting(level, blocks);
    }

    @Override
    void show(Level level, Mob creature, int count) {
        FocusEffects.melting(level, creature, count);
    }

    @Override
    int hum(Level level, Vec3 at, boolean creature) {
        sound(level, at, SoundEvents.FIRE_AMBIENT.getLocation(), creature ? 0.3f : 2f);
        return 24;
    }
}
