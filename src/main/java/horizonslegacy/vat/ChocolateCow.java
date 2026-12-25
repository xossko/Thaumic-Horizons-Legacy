package horizonslegacy.vat;

import horizonslegacy.construct.ConstructContent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** A cow that gives chocolate milk (Thaumic Horizons' EntityChocolateCow). */
public class ChocolateCow extends Cow {
    public ChocolateCow(EntityType<? extends ChocolateCow> type, Level level) {
        super(type, level);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.BUCKET) || isBaby()) {
            return super.mobInteract(player, hand);
        }
        player.playSound(SoundEvents.COW_MILK, 1f, 1f);
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ConstructContent.CHOCOLATE_MILK_BUCKET.get())));
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
