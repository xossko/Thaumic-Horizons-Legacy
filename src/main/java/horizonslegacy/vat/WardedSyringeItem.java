package horizonslegacy.vat;

import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.Level;

/** An empty syringe: takes a sample of a creature's blood, or its user's own (Thaumic Horizons' ItemSyringeEmpty). */
public class WardedSyringeItem extends SteadyItem implements CreatureTool {
    public WardedSyringeItem(Properties properties) {
        super(properties);
    }

    /** Whether a creature has blood that a clone can be grown of. */
    static boolean bleeds(LivingEntity creature) {
        return creature instanceof Mob && creature.getMobType() != MobType.UNDEAD && !(creature instanceof Npc) && !(creature instanceof Merchant)
                && creature.getType().getCategory() != MobCategory.MONSTER && creature.getType().getCategory() != MobCategory.MISC;
    }

    @Override
    public void useOn(ItemStack stack, Player player, LivingEntity creature) {
        if (!player.level().isClientSide && bleeds(creature)) {
            fill(stack, player, BloodSampleItem.of(creature));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            fill(stack, player, new ItemStack(VatContent.BLOOD_SYRINGE.get()));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private void fill(ItemStack stack, Player player, ItemStack filled) {
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        if (!player.getInventory().add(filled)) {
            player.drop(filled, false);
        }
    }
}
