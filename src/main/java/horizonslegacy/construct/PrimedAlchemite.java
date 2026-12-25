package horizonslegacy.construct;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Alchemite with its fuse lit (Thaumic Horizons' EntityAlchemitePrimed). */
public class PrimedAlchemite extends PrimedTnt {
    private static final double HOP = 0.02;

    @Nullable
    private LivingEntity igniter;

    public PrimedAlchemite(EntityType<? extends PrimedAlchemite> type, Level level) {
        super(type, level);
    }

    /** Lit at a place, by its bottom, by somebody or by nobody; it hops a little. */
    public PrimedAlchemite(Level level, Vec3 at, @Nullable LivingEntity igniter) {
        this(ConstructContent.PRIMED_ALCHEMITE.get(), level);
        this.igniter = igniter;
        moveTo(at);
        double way = random.nextDouble() * Math.PI * 2;
        setDeltaMovement(Math.sin(way) * HOP, 0.2, Math.cos(way) * HOP);
    }

    @Nullable
    @Override
    public LivingEntity getOwner() {
        return igniter;
    }

    @Override
    protected void explode() {
        if (level() instanceof ServerLevel level) {
            AlchemiteExplosion.at(level, this, new Vec3(getX(), getY(0.5), getZ()));
        }
    }
}
