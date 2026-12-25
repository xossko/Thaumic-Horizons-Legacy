package horizonslegacy.planar;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The frame round an open gateway, five wide and five high with the receptacle in the middle of its top (Thaumic Horizons' BlockGatewayPortal). */
public class PlanarGatewayBlock extends Block {
    /** The direction the frame runs along. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    /** A place in the frame. "Low" is the side of the smaller coordinate, "high" the other. */
    public enum Part implements StringRepresentable {
        LOW_TOP, LOW, LOW_BOTTOM, TOP_LOW, BOTTOM, TOP_HIGH, HIGH_TOP, HIGH, HIGH_BOTTOM;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public PlanarGatewayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(PART, Part.BOTTOM));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, PART);
    }

    /** A part of the frame taken away shuts the gateway, which leaves the frame whole again. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (!next.is(this) && !level.isClientSide) {
            KeystoneReceptacleBlockEntity receptacle = KeystoneReceptacleBlockEntity.over(level, pos, state.getValue(AXIS));
            if (receptacle != null) {
                receptacle.close();
            }
        }
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
