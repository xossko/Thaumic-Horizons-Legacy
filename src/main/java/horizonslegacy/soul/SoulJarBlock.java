package horizonslegacy.soul;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A warded jar with a creature or a soul in it (Thaumic Horizons' BlockSoulJar). */
public class SoulJarBlock extends MachineBlock {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 12, 13);

    public SoulJarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulJarBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1f;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof SoulJarBlockEntity jar ? jar.asItem() : super.getCloneItemStack(level, pos, state);
    }

    /** Broken by a creative player it still drops what it holds, for that is one of its kind. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof SoulJarBlockEntity jar && (jar.holdsCreature() || jar.holdsSoul())) {
            Block.popResource(level, pos, jar.asItem());
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
