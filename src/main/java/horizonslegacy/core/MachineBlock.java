package horizonslegacy.core;

import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a block entity, drawn from its JSON model (vanilla's base class draws nothing). */
public abstract class MachineBlock extends BaseEntityBlock {
    protected MachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
