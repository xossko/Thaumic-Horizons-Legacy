package horizonslegacy.planar;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The bones of something from before the world; smoke comes off them (Thaumic Horizons' BlockLeviathan). */
public class PrimordialFossilBlock extends Block {
    private static final double OUT = 0.0625;

    public PrimordialFossilBlock(Properties properties) {
        super(properties);
    }

    /** One puff in ten looks at each open face. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            if (random.nextInt(10) != 0 || level.getBlockState(beside).isSolidRender(level, beside)) {
                continue;
            }
            level.addParticle(ParticleTypes.SMOKE, along(side, Direction.Axis.X, pos.getX(), random), along(side, Direction.Axis.Y, pos.getY(), random),
                    along(side, Direction.Axis.Z, pos.getZ(), random), 0, 0, 0);
        }
    }

    /** A place just outside the face along its own axis, anywhere on the face along the others. */
    private static double along(Direction side, Direction.Axis axis, int block, RandomSource random) {
        if (side.getAxis() != axis) {
            return block + random.nextFloat();
        }
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? block + 1 + OUT : block - OUT;
    }
}
