package horizonslegacy.vat;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** An item whose use on a creature comes before what the creature itself makes of the click: before a horse is mounted or a dog sits. */
interface CreatureTool {
    /** The item was used on this creature; called on both sides. */
    void useOn(ItemStack stack, Player player, LivingEntity creature);

    /** Listens for the clicks. */
    final class Clicks {
        private Clicks() {
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public static void clicked(PlayerInteractEvent.EntityInteract event) {
            if (event.getItemStack().getItem() instanceof CreatureTool tool && event.getTarget() instanceof LivingEntity creature
                    && !(creature instanceof Player) && creature.isAlive() && !event.getEntity().isSpectator()) {
                tool.useOn(event.getItemStack(), event.getEntity(), creature);
                // the click is used up either way, or the item would next be used on nothing
                event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
                event.setCanceled(true);
            }
        }
    }
}
