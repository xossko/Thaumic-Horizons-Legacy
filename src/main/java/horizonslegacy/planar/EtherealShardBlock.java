package horizonslegacy.planar;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;

/** The ethereal shard: a node made by hand, filled with ethereal essences (Thaumic Horizons' BlockSyntheticNode). */
public class EtherealShardBlock extends MachineBlock {
    private static final VoxelShape SHAPE = box(4.8, 0, 4.8, 11.2, 16, 11.2);

    public EtherealShardBlock(Properties properties) {
        super(properties);
    }

    /** Its renderer draws all of it. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EtherealShardBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PlanarContent.ETHEREAL_SHARD_ENTITY.get(),
                level.isClientSide ? EtherealShardBlockEntity::clientTick : EtherealShardBlockEntity::serverTick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** It takes the whole stack of ethereal essences in the hand. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        Aspect aspect = ThaumicLegacyApi.essentia().wispEssenceAspect(held);
        if (aspect == null || !(level.getBlockEntity(pos) instanceof EtherealShardBlockEntity shard)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            shard.addEssences(aspect, held.getCount());
            if (!player.getAbilities().instabuild) {
                held.setCount(0);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof EtherealShardBlockEntity shard) {
            shard.dropEssences();
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
