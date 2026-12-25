package horizonslegacy.construct;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** Alchemite: lit like TNT, and takes apart into essentia what it blows up (Thaumic Horizons' BlockAlchemite). */
public class AlchemiteBlock extends TntBlock {
    public AlchemiteBlock(Properties properties) {
        super(properties);
    }

    /** Puts lit alchemite there. Server. */
    static PrimedAlchemite light(Level level, BlockPos pos, @Nullable LivingEntity igniter) {
        PrimedAlchemite lit = new PrimedAlchemite(level, Vec3.atBottomCenterOf(pos), igniter);
        level.addFreshEntity(lit);
        level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
        return lit;
    }

    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (!level.isClientSide) {
            light(level, pos, igniter);
            level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1f, 1f);
        }
    }

    /** Another blast lights it with a short fuse. */
    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion blast) {
        if (!level.isClientSide) {
            PrimedAlchemite lit = light(level, pos, blast.getIndirectSourceEntity());
            lit.setFuse(level.random.nextInt(lit.getFuse() / 4) + lit.getFuse() / 8);
        }
    }
}
