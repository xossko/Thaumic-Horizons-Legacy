package horizonslegacy.construct;

import horizonslegacy.core.Reequip;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

/** A bucket of chocolate milk: drunk, it cures what milk cures and leaves the bucket (Thaumic Horizons' ItemBucketChocolate). */
public class ChocolateMilkItem extends MilkBucketItem {
    public ChocolateMilkItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!level.isClientSide) {
            drinker.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
        }
        return super.finishUsingItem(stack, level, drinker);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return Reequip.legacy(old, now, slotChanged);
    }

    /** No tank takes it for milk. */
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag tag) {
        return null;
    }
}
