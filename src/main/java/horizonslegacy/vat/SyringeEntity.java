package horizonslegacy.vat;

import net.minecraft.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A syringe shot by the injector: whoever it hits gets its injection (Thaumic Horizons' EntitySyringe). */
public class SyringeEntity extends AbstractArrow {
    private static final double DAMAGE = 1.5;
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(SyringeEntity.class, EntityDataSerializers.INT);
    private ItemStack injection = ItemStack.EMPTY;

    public SyringeEntity(EntityType<? extends SyringeEntity> type, Level level) {
        super(type, level);
        setBaseDamage(DAMAGE);
    }

    /** A syringe on its way from someone's injector. */
    SyringeEntity(Level level, LivingEntity shooter, ItemStack injection) {
        super(VatContent.SYRINGE.get(), shooter, level);
        setBaseDamage(DAMAGE);
        setInjection(injection);
    }

    /** A syringe from a dispenser. */
    SyringeEntity(Level level, Position from, ItemStack injection) {
        super(VatContent.SYRINGE.get(), from.x(), from.y(), from.z(), level);
        setBaseDamage(DAMAGE);
        setInjection(injection);
        pickup = Pickup.ALLOWED;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COLOUR, 0xFF0000);
    }

    private void setInjection(ItemStack injection) {
        this.injection = injection.copyWithCount(1);
        entityData.set(COLOUR, InjectionItem.colour(injection));
    }

    /** The colour of the blood in it. */
    public int colour() {
        return entityData.get(COLOUR);
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        InjectionItem.inject(injection, target, getOwner() instanceof LivingEntity shooter ? shooter : null);
    }

    @Override
    protected ItemStack getPickupItem() {
        return injection.copy();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("injection", injection.save(new CompoundTag()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setInjection(ItemStack.of(tag.getCompound("injection")));
    }
}
