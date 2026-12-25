package horizonslegacy.vat;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;

/** The blood of a creature, to grow another like it from (Thaumic Horizons' ItemSyringeBloodSample). */
public class BloodSampleItem extends SteadyItem {
    private static final String CREATURE = "creature";

    public BloodSampleItem(Properties properties) {
        super(properties);
    }

    /** A sample of this creature. */
    public static ItemStack of(LivingEntity creature) {
        ItemStack sample = new ItemStack(VatContent.BLOOD_SAMPLE.get());
        sample.getOrCreateTag().put(CREATURE, CreatureData.anonymous(CreatureData.save(creature)));
        return sample;
    }

    /** The creature of a sample as data, or null when the stack is no sample of one. */
    @Nullable
    static CompoundTag creature(ItemStack stack) {
        CompoundTag tag = stack.is(VatContent.BLOOD_SAMPLE.get()) ? stack.getTag() : null;
        return tag != null && tag.contains(CREATURE, Tag.TAG_COMPOUND) ? tag.getCompound(CREATURE) : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag creature = creature(stack);
        return Component.translatable("item.horizonslegacy.blood_sample.of",
                creature == null ? Component.translatable("tooltip.horizonslegacy.blood_sample.invalid") : CreatureJar.name(creature));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (creature(stack) == null) {
            return;
        }
        lines.add(Component.translatable("tooltip.horizonslegacy.blood_sample.cost").withStyle(ChatFormatting.GRAY));
        AspectList price = VatGrowth.price(stack);
        for (Aspect aspect : price.byAmount()) {
            lines.add((VatResearch.isAspectKnown(aspect) ? aspect.name().copy().append(" x" + price.get(aspect))
                    : Component.translatable("tc.aspect.unknown")).withStyle(ChatFormatting.GRAY));
        }
    }
}
