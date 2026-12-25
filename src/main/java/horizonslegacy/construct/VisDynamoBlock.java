package horizonslegacy.construct;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The vis dynamo: gives the vis of a wand held to it to the vis network (Thaumic Horizons' BlockVisDynamo). */
public class VisDynamoBlock extends MachineBlock {
    public VisDynamoBlock(Properties properties) {
        super(properties);
    }

    /** A wand feeds it; without one its switches open. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (ThaumicLegacyApi.wands().isWand(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof VisDynamoBlockEntity dynamo) {
            player.openMenu(dynamo);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VisDynamoBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ConstructContent.VIS_DYNAMO_ENTITY.get(),
                level.isClientSide ? DynamoBlockEntity::clientTick : DynamoBlockEntity::serverTick);
    }
}
