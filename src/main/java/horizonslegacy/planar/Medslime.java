package horizonslegacy.planar;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A slime that bursts on a hurt player and heals them (Thaumic Horizons' EntityMedSlime). */
public class Medslime extends Slime {
    /** How near it must come, in parts of its size. */
    private static final double TOUCH = 0.6;

    public Medslime(EntityType<? extends Medslime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.ITEM_SNOWBALL;
    }

    /** It never harms a player. */
    @Override
    public void playerTouch(Player player) {
        double reach = TOUCH * getSize();
        if (!(level() instanceof ServerLevel level) || !isAlive() || !player.isAlive() || player.getHealth() >= player.getMaxHealth()
                || distanceToSqr(player) >= reach * reach || !hasLineOfSight(player)) {
            return;
        }
        player.heal(getAttackDamage() + 1);
        playSound(SoundEvents.SLIME_ATTACK, 1f, (random.nextFloat() - random.nextFloat()) * 0.2f + 1f);
        playSound(SoundEvents.GENERIC_EXPLODE, 1f, 1f);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 1, 0, 0, 0, 0);
        discard(); // it is spent, so it does not split
    }
}
