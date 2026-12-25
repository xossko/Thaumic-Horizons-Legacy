package horizonslegacy.planar;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The receptacle that opens a gateway with a keystone (Thaumic Horizons' BlockSlot). */
public class KeystoneReceptacleBlock extends MachineBlock {
    public KeystoneReceptacleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KeystoneReceptacleBlockEntity(pos, state);
    }

    /** An imprinted keystone goes in, an empty hand takes it out again. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KeystoneReceptacleBlockEntity receptacle)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (receptacle.keystone().isEmpty()) {
            if (!held.is(PlanarContent.PLANAR_KEYSTONE.get()) || PlanarKeystoneItem.plane(held) < 0) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                receptacle.insert(held.copyWithCount(1));
                held.shrink(1); // in creative too: the one keystone is in the receptacle now
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!held.isEmpty() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, receptacle.remove());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof KeystoneReceptacleBlockEntity receptacle) {
            popResource(level, pos, receptacle.remove());
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
