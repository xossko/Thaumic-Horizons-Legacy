package horizonslegacy.focus;

import horizonslegacy.construct.WholeBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.FocusUpgrade;

/** The focus that takes things apart into crystallised essentia (Thaumic Horizons' ItemFocusDisintegration). */
public class DisintegrationFocus extends BreakingFocus {
    private static final int COLOUR = 0x7900BF;

    public DisintegrationFocus(Properties properties) {
        super(properties, COLOUR, COLOUR, price(30), price(12));
    }

    private static AspectList price(int centivis) {
        return new AspectList().add(Aspects.get("ignis"), centivis).add(Aspects.get("perditio"), centivis).add(Aspects.get("terra"), centivis);
    }

    @Override
    public List<FocusUpgrade> upgradesAt(ItemStack focus, int rank) {
        return rank == 3 ? List.of(FocusUpgrade.FRUGAL, FocusUpgrade.POTENCY, FocusUpgrade.ENLARGE) : List.of(FocusUpgrade.FRUGAL, FocusUpgrade.POTENCY);
    }

    @Override
    float hardness(Level level, BlockPos pos, BlockState state) {
        return aspects(new ItemStack(state.getBlock())).isEmpty() ? -1f : state.getDestroySpeed(level, pos);
    }

    @Override
    float speed(int potency) {
        return 0.05f + potency * 0.015f;
    }

    private static AspectList aspects(ItemStack stack) {
        return stack.isEmpty() ? new AspectList() : ThaumicLegacyApi.aspects().of(stack);
    }

    /** Crystals are apart already, and what lies in a thing that does not spill it is left alone. */
    @Override
    boolean changes(Level level, ItemStack lying) {
        return ThaumicLegacyApi.essentia().crystalEssenceAspect(lying) == null && !aspects(lying).isEmpty()
                && (BlockItem.getBlockEntityData(lying) == null || Block.byItem(lying.getItem()) instanceof ShulkerBoxBlock);
    }

    @Override
    void change(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, ItemStack focus) {
        AspectList aspects = aspects(new ItemStack(state.getBlock()));
        removeOtherHalf(level, pos, state);
        if (level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity box) {
            // alone among the vanilla containers it keeps its items for its own drop
            Containers.dropContents(level, pos, box);
        } else if (state.hasBlockEntity()) {
            aspects = apart(level, pos, state, aspects);
        }
        level.removeBlock(pos, false);
        Vec3 middle = Vec3.atCenterOf(pos);
        Dissolve.scatter(level, middle, aspects, 1);
        FocusEffects.gone(level, middle);
    }

    /** The aspects a block comes apart into, with the essentia a jar holds; one that keeps anything else for its own drop is left whole. */
    private static AspectList apart(ServerLevel level, BlockPos pos, BlockState state, AspectList plain) {
        AspectList aspects = plain;
        for (ItemStack whole : WholeBlock.of(level, pos, state, level.getBlockEntity(pos))) {
            if (BlockItem.getBlockEntityData(whole) != null) {
                Block.popResource(level, pos, whole);
                return new AspectList();
            }
            if (whole.hasTag()) {
                aspects = aspects(whole);
            }
        }
        return aspects;
    }

    /** The other half of a door, a bed or a tall plant goes too: left behind, it would drop the whole thing. */
    private static void removeOtherHalf(Level level, BlockPos pos, BlockState state) {
        BlockPos other = null;
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            other = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        } else if (state.getBlock() instanceof BedBlock) {
            other = pos.relative(BedBlock.getConnectedDirection(state));
        }
        if (other != null && level.getBlockState(other).is(state.getBlock())) {
            level.setBlock(other, level.getFluidState(other).createLegacyBlock(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    /** The whole stack comes apart for the price of one. */
    @Override
    void change(ServerLevel level, ItemEntity lying) {
        ItemStack stack = lying.getItem();
        AspectList aspects = aspects(stack);
        Vec3 at = lying.position();
        // whatever the item holds spills out of it, as when it burns
        stack.onDestroyed(lying);
        lying.discard();
        Dissolve.scatter(level, at, aspects, stack.getCount());
        FocusEffects.gone(level, at);
    }

    @Override
    void harm(Mob creature, int potency, ItemStack focus) {
        int enervation = rank(focus, FocusUpgrades.ENERVATION);
        if (enervation > 0) {
            creature.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
        }
        creature.hurt(Dissolve.source(creature.level()), 0.5f + 0.25f * potency + 0.5f * enervation);
    }

    @Override
    void show(Level level, Vec3 at, int count) {
        FocusEffects.dissolving(level, at, count);
    }

    @Override
    void show(Level level, List<BlockPos> blocks) {
        FocusEffects.fraying(level, blocks);
    }

    @Override
    void show(Level level, Mob creature, int count) {
        FocusEffects.fraying(level, creature, count);
    }

    @Override
    int hum(Level level, Vec3 at, boolean creature) {
        sound(level, at, LegacyIds.Sounds.ZAP, 0.3f);
        return 2;
    }
}
