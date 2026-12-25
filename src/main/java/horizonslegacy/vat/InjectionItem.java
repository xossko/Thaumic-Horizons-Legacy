package horizonslegacy.vat;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;

/**
 * Blood that the seroconverter gave powers to, in a syringe or in a phial. A syringe is used on oneself or stuck into someone in a fight; a
 * phial bursts where it is thrown. Both are shot by the injector. (Thaumic Horizons' ItemSyringeInjection.)
 */
public class InjectionItem extends SteadyItem {
    private static final int USE_TICKS = 8;
    private static final float THROW = 0.75f;
    private static final int RED = 0xFF0000;
    private final boolean phial;

    public InjectionItem(Properties properties, boolean phial) {
        super(properties);
        this.phial = phial;
    }

    /** An injection, or a blast phial, with these effects. */
    public static ItemStack of(boolean phial, List<MobEffectInstance> effects, int colour) {
        ItemStack stack = new ItemStack((phial ? VatContent.BLAST_PHIAL : VatContent.INJECTION).get());
        PotionUtils.setCustomEffects(stack, effects);
        stack.getOrCreateTag().putInt(PotionUtils.TAG_CUSTOM_POTION_COLOR, colour);
        return stack;
    }

    public boolean isPhial() {
        return phial;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || phial && !PotionUtils.getCustomEffects(stack).isEmpty();
    }

    /** The colour of the blood in a syringe or a phial of any kind. */
    public static int colour(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(PotionUtils.TAG_CUSTOM_POTION_COLOR, Tag.TAG_ANY_NUMERIC) ? tag.getInt(PotionUtils.TAG_CUSTOM_POTION_COLOR) : RED;
    }

    /** How a dispenser shoots it. */
    static final class Shot extends AbstractProjectileDispenseBehavior {
        @Override
        protected Projectile getProjectile(Level level, Position from, ItemStack stack) {
            return stack.is(VatContent.BLAST_PHIAL.get()) ? new BlastPhialEntity(level, from, stack.copyWithCount(1)) : new SyringeEntity(level, from, stack);
        }
    }

    /** Gives someone the effects of an injection. */
    static void inject(ItemStack stack, LivingEntity into, @Nullable LivingEntity by) {
        for (MobEffectInstance effect : PotionUtils.getMobEffects(stack)) {
            if (effect.getEffect().isInstantenous()) {
                effect.getEffect().applyInstantenousEffect(by, by, into, effect.getAmplifier(), 1);
            } else {
                into.addEffect(new MobEffectInstance(effect), by);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!phial) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5f,
                0.4f / (level.random.nextFloat() * 0.4f + 0.8f));
        if (!level.isClientSide) {
            level.addFreshEntity(BlastPhialEntity.thrown(level, player, stack, THROW));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide) {
            inject(stack, user, user);
        }
        if (user instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
            if (player.getAbilities().instabuild) {
                return stack;
            }
        }
        stack.shrink(1);
        return stack;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            inject(stack, target, attacker);
        }
        if (!(attacker instanceof Player player) || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        PotionUtils.addPotionTooltip(stack, lines, 1f);
    }
}
