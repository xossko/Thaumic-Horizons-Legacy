package horizonslegacy.vat;

import horizonslegacy.core.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The liquid inside a formed vat, which can be breathed (Thaumic Horizons' BlockVatInterior). */
public class VatInteriorBlock extends MachineBlock {
    private static final double DRAG = 0.8;
    private static final double SINK = -0.05;

    public VatInteriorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VatPartBlockEntity(pos, state);
    }

    /** The glass round it shows the liquid. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1f;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.setAirSupply(entity.getMaxAirSupply());
        entity.resetFallDistance();
        entity.clearFire();
        if (!(entity instanceof Player player && player.getAbilities().flying)) {
            // a body floats in it and sinks slowly
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x * DRAG, Math.max(motion.y, SINK), motion.z * DRAG);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return VatClicks.click(state, level, pos, player, hand, hit, true);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock())) {
            VatShape.partGone(level, pos, state);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
