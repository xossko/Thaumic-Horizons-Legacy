package horizonslegacy.vat;

import horizonslegacy.core.MachineBlock;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The solid blocks of a formed vat: its base (the lower half) and its lid. The middle of the lid holds the vat itself, the
 * middles of the base's sides take essentia in. (Thaumic Horizons' BlockVatSolid.)
 */
public class VatCasingBlock extends MachineBlock {
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final EnumProperty<VatSpot> SPOT = EnumProperty.create("spot", VatSpot.class);

    /** Whether it is drawn by a light of its own instead of that of the world. The client knows. */
    public static volatile BooleanSupplier ownLight = () -> false;

    public VatCasingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HALF, Half.TOP).setValue(SPOT, VatSpot.CENTER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, SPOT);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(HALF) == Half.TOP) {
            return state.getValue(SPOT) == VatSpot.CENTER ? new VatBlockEntity(pos, state) : new VatPartBlockEntity(pos, state);
        }
        return state.getValue(SPOT).side() ? new VatConnectorBlockEntity(pos, state) : new VatPartBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, VatContent.VAT.get(), VatBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return VatClicks.click(state, level, pos, player, hand, hit, state.getValue(HALF) == Half.TOP && state.getValue(SPOT) == VatSpot.CENTER);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(VatShape.plain(state).getBlock());
    }

    /** Breaks into what it was made of. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        return VatShape.plain(state).getDrops(loot);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock())) {
            VatShape.partGone(level, pos, state);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
