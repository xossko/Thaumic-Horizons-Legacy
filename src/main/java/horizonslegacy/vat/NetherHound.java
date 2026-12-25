package horizonslegacy.vat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;

/** A wolf that no fire harms and that breathes fire at what it fights (Thaumic Horizons' EntityNetherHound). */
public class NetherHound extends Wolf {
    private static final double REACH = 7;
    private static final int SOUND_TIME = 10;

    public NetherHound(EntityType<? extends NetherHound> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) {
            return;
        }
        LivingEntity foe = getTarget() != null ? getTarget() : getLastHurtByMob();
        if (foe != null && foe.isAlive() && !isAlliedTo(foe) && facing() == foe && hasLineOfSight(foe)) {
            SoundEvent roar = BuiltInRegistries.SOUND_EVENT.get(LegacyIds.Sounds.FIRELOOP);
            if (roar != null && tickCount % SOUND_TIME == 0) {
                playSound(roar, 0.33f, 2f);
            }
            level().addFreshEntity(new HoundEmber(this));
        }
    }

    /** The first creature its nose points at. */
    @Nullable
    private Entity facing() {
        Vec3 look = getViewVector(1f).scale(REACH);
        Vec3 eyes = getEyePosition();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(this, eyes, eyes.add(look), getBoundingBox().expandTowards(look).inflate(1),
                other -> other instanceof LivingEntity && other.isPickable() && !other.isSpectator(), REACH * REACH);
        return hit == null ? null : hit.getEntity();
    }
}
