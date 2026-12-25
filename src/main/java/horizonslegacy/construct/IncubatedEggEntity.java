package horizonslegacy.construct;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** An incubated egg in flight: a chick hatches wherever it breaks (Thaumic Horizons' EntityEggIncubated). */
public class IncubatedEggEntity extends ThrowableItemProjectile {
    private static final byte BROKEN = 3;
    private static final int NEWLY_HATCHED = -24000;

    public IncubatedEggEntity(EntityType<? extends IncubatedEggEntity> type, Level level) {
        super(type, level);
    }

    /** Thrown by a creature. */
    public IncubatedEggEntity(Level level, LivingEntity thrower) {
        super(ConstructContent.INCUBATED_EGG_ENTITY.get(), thrower, level);
    }

    /** From a dispenser. */
    public IncubatedEggEntity(Level level, double x, double y, double z) {
        super(ConstructContent.INCUBATED_EGG_ENTITY.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ConstructContent.INCUBATED_EGG.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), 0f);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide) {
            return;
        }
        Chicken chick = EntityType.CHICKEN.create(level());
        if (chick != null) {
            chick.setAge(NEWLY_HATCHED);
            chick.moveTo(getX(), getY(), getZ(), getYRot(), 0f);
            level().addFreshEntity(chick);
        }
        level().broadcastEntityEvent(this, BROKEN);
        discard();
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event != BROKEN) {
            super.handleEntityEvent(event);
            return;
        }
        for (int i = 0; i < 8; i++) {
            level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), (random.nextDouble() - 0.5) * 0.08,
                    (random.nextDouble() - 0.5) * 0.08, (random.nextDouble() - 0.5) * 0.08);
        }
    }
}
