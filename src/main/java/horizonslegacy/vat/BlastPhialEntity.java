package horizonslegacy.vat;

import horizonslegacy.core.Effects;
import net.minecraft.core.Position;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A blast phial in flight: bursts as a splash potion does, in a cloud of its blood's colour at its brightest (Thaumic Horizons' EntityBlastPhial). */
public class BlastPhialEntity extends ThrownPotion {
    private static final int PUFFS = 8;
    private static final int SPARKS = 14;
    private static final int BRIGHTEST = 0xF8;

    public BlastPhialEntity(EntityType<? extends BlastPhialEntity> type, Level level) {
        super(type, level);
    }

    /** A phial on its way from someone's hand, in the direction they look. */
    static BlastPhialEntity thrown(Level level, LivingEntity thrower, ItemStack phial, float speed) {
        BlastPhialEntity thrown = new BlastPhialEntity(VatContent.BLAST_PHIAL_ENTITY.get(), level);
        thrown.setPos(thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ());
        thrown.setOwner(thrower);
        thrown.setItem(phial);
        thrown.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0f, speed, 1f);
        return thrown;
    }

    /** A phial from a dispenser. */
    BlastPhialEntity(Level level, Position from, ItemStack phial) {
        this(VatContent.BLAST_PHIAL_ENTITY.get(), level);
        setPos(from.x(), from.y(), from.z());
        setItem(phial);
    }

    /** The same colour with its strongest part at the brightest: blood that harms is almost black, and a burst of it could hardly be seen. */
    static int vivid(int colour) {
        int red = colour >> 16 & 0xFF;
        int green = colour >> 8 & 0xFF;
        int blue = colour & 0xFF;
        int most = Math.max(1, Math.max(red, Math.max(green, blue)));
        return red * BRIGHTEST / most << 16 | green * BRIGHTEST / most << 8 | blue * BRIGHTEST / most;
    }

    @Override
    protected void onHit(HitResult hit) {
        if (level().isClientSide) {
            super.onHit(hit);
            return;
        }
        int colour = vivid(InjectionItem.colour(getItem()));
        ItemStack bright = getItem().copy();
        bright.getOrCreateTag().putInt(PotionUtils.TAG_CUSTOM_POTION_COLOR, colour); // the splash's swirls take it from there
        setItem(bright);
        super.onHit(hit);
        Vec3 at = position().add(0, 0.2, 0);
        for (int i = 0; i < PUFFS; i++) {
            Vec3 way = new Vec3(1, 0.25, 0).yRot(Mth.TWO_PI * i / PUFFS);
            Effects.service().puff(level(), at.add(way.scale(0.3)), way, colour, 1.5f);
        }
        for (int i = 0; i < SPARKS; i++) {
            Vec3 motion = new Vec3(random.nextGaussian(), random.nextDouble() * 2, random.nextGaussian()).scale(0.08);
            Effects.service().sparkle(level(), at, motion, colour, 1.5f, 12 + random.nextInt(12), 0.2f, false, true);
        }
    }

    @Override
    protected Item getDefaultItem() {
        return VatContent.BLAST_PHIAL.get();
    }
}
