package horizonslegacy.focus.lens;

import horizonslegacy.core.Reequip;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** The case for eighteen lenses, held or worn on the belt (Thaumic Horizons' ItemLensCase). */
public class LensCaseItem extends Item {
    public static final int SLOTS = 18;
    private static final String LENSES = "Lenses";
    private static final String SLOT = "Slot";

    public LensCaseItem(Properties properties) {
        super(properties);
    }

    /** What is in the case: copies, by slot. */
    public static NonNullList<ItemStack> contents(ItemStack box) {
        NonNullList<ItemStack> lenses = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        CompoundTag tag = box.getTag();
        if (tag != null) {
            for (Tag each : tag.getList(LENSES, Tag.TAG_COMPOUND)) {
                CompoundTag saved = (CompoundTag) each;
                int slot = saved.getByte(SLOT) & 0xFF;
                if (slot < SLOTS) {
                    lenses.set(slot, ItemStack.of(saved));
                }
            }
        }
        return lenses;
    }

    public static void store(ItemStack box, List<ItemStack> lenses) {
        ListTag list = new ListTag();
        for (int slot = 0; slot < lenses.size(); slot++) {
            if (!lenses.get(slot).isEmpty()) {
                CompoundTag saved = lenses.get(slot).save(new CompoundTag());
                saved.putByte(SLOT, (byte) slot);
                list.add(saved);
            }
        }
        if (list.isEmpty()) {
            box.removeTagKey(LENSES);
        } else {
            box.addTagElement(LENSES, list);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack box = player.getItemInHand(hand);
        if (player instanceof ServerPlayer opener) {
            int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
            NetworkHooks.openScreen(opener, new SimpleMenuProvider((window, inventory, p) -> new LensCaseMenu(window, inventory, slot), box.getHoverName()),
                    out -> out.writeVarInt(slot));
        }
        return InteractionResultHolder.sidedSuccess(box, level.isClientSide);
    }

    /** The lenses survive a case that burns. */
    @Override
    public void onDestroyed(ItemEntity lying) {
        ItemUtils.onContainerDestroyed(lying, contents(lying.getItem()).stream().filter(lens -> !lens.isEmpty()));
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return Reequip.legacy(before, after, slotChanged);
    }
}
