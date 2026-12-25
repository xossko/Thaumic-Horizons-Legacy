package horizonslegacy.construct;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** The crumbs of a block that comes alive or falls apart, without the sound of breaking (Thaumic Horizons' PacketFXBlocksplosion). */
public final class BlockCrumbs {
    private static final int COUNT = 64;

    private BlockCrumbs() {
    }

    /** Shows them to the players near by. */
    public static void show(ServerLevel level, BlockPos pos, BlockState state) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, COUNT, 0.25, 0.25, 0.25,
                0.05);
    }
}
