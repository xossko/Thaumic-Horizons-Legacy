package horizonslegacy.construct;

import horizonslegacy.focus.FocusEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import top.theillusivec4.curios.api.CuriosApi;

/** The mirrored amulet at its wearer's death: what they drop leaves through the mirror. Forge's bus. */
public final class MirroredAmuletEvents {
    /** The game time of the death an amulet was worn at: one that only lay in the pack does nothing. */
    private static final String WORN_AT = "horizonslegacy:worn_at_death";

    private MirroredAmuletEvents() {
    }

    /** Last of all, when nobody has kept the player alive. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mark(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CuriosApi.getCuriosInventory(player).ifPresent(worn -> worn.findFirstCurio(MirroredAmuletItem::linked)
                    .ifPresent(amulet -> amulet.stack().getTag().putLong(WORN_AT, player.level().getGameTime())));
        }
    }

    /** After Curios has added what was worn. With keepInventory nothing drops, and the amulet stays. */
    @SubscribeEvent
    public static void send(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        ItemEntity amulet = event.getDrops().stream().filter(drop -> wornNow(drop.getItem(), level)).findFirst().orElse(null);
        if (amulet == null) {
            return;
        }
        ItemStack link = amulet.getItem();
        link.getTag().remove(WORN_AT);
        boolean[] sent = {false};
        event.getDrops().removeIf(drop -> {
            if (drop == amulet) {
                return false;
            }
            ItemStack stack = drop.getItem();
            ItemStack left = ThaumicLegacyApi.world().sendThroughMirror(level, link, stack);
            sent[0] |= left.getCount() < stack.getCount();
            drop.setItem(left);
            return left.isEmpty();
        });
        if (!sent[0]) {
            return; // no mirror there, or nothing to send: the amulet drops like anything
        }
        event.getDrops().remove(amulet);
        FocusEffects.capture(level, player.getEyePosition());
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), ForgeRegistries.SOUND_EVENTS.getValue(LegacyIds.Sounds.CRAFTFAIL),
                SoundSource.PLAYERS, 1f, 1f);
        leavePearl(level, player);
    }

    private static boolean wornNow(ItemStack stack, ServerLevel level) {
        CompoundTag tag = MirroredAmuletItem.linked(stack) ? stack.getTag() : null;
        return tag != null && tag.contains(WORN_AT) && tag.getLong(WORN_AT) == level.getGameTime();
    }

    /** The primordial pearl of the amulet, as Thaumic Legacy leaves its own: it neither burns nor vanishes. */
    private static void leavePearl(ServerLevel level, ServerPlayer player) {
        ItemStack pearl = new ItemStack(ForgeRegistries.ITEMS.getValue(LegacyIds.Items.PRIMORDIAL_PEARL));
        EntityType<?> lasting = ForgeRegistries.ENTITY_TYPES.getValue(LegacyIds.Entities.PERMANENT_ITEM);
        Entity made = lasting == null ? null : lasting.create(level);
        ItemEntity lying = made instanceof ItemEntity item ? item : new ItemEntity(EntityType.ITEM, level);
        lying.setItem(pearl);
        lying.setDefaultPickUpDelay();
        lying.moveTo(player.getX(), player.getY(), player.getZ());
        level.addFreshEntity(lying);
    }
}
