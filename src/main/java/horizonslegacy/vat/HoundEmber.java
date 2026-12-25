package horizonslegacy.vat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** One of the many small flames of a nether hound's breath: it slows down as it flies and dies on the first thing it meets. */
public class HoundEmber extends ThrowableProjectile {
    /** How long it glows, in ticks. */
    public static final int LIFE = 20;
    private static final float SCATTER = 8;
    private static final float DAMAGE = 1;
    private static final int BURN_SECONDS = 4;
    private static final float FIRE_CHANCE = 0.025f;

    public HoundEmber(EntityType<? extends HoundEmber> type, Level level) {
        super(type, level);
    }

    HoundEmber(NetherHound hound) {
        super(VatContent.HOUND_EMBER.get(), hound, hound.level());
        Vec3 look = hound.getViewVector(1f);
        shoot(look.x, look.y, look.z, 1f, SCATTER);
        setPos(position().add(getDeltaMovement()));
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected float getGravity() {
        return 0;
    }

    @Override
    public void tick() {
        setDeltaMovement(getDeltaMovement().scale(0.95));
        super.tick();
        if (!level().isClientSide && tickCount > LIFE) {
            discard();
        }
    }

    /** It leaves the hound's friends alone. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && (getOwner() == null || !getOwner().isAlliedTo(target)) && !(target instanceof HoundEmber);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        Entity target = hit.getEntity();
        if (level().isClientSide || target.fireImmune()) {
            return;
        }
        DamageSource fire = new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.FIREBALL), this,
                getOwner());
        if (target.hurt(fire, DAMAGE)) {
            target.setSecondsOnFire(BURN_SECONDS);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        if (level() instanceof ServerLevel level && random.nextFloat() < FIRE_CHANCE && level.isEmptyBlock(pos)
                && ForgeEventFactory.getMobGriefingEvent(level, getOwner())) {
            level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) {
            discard();
        }
    }
}
