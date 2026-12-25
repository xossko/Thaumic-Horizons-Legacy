package horizonslegacy.focus.lens;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import thaumiclegacy.api.gear.RevealingGear;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/** The lens in a piece of revealing headgear: the whole stack in the headgear's data, so that a name given to it lasts. */
public final class WornLens {
    public static final String TAG = "HorizonsLens";

    private WornLens() {
    }

    public static boolean takes(ItemStack gear) {
        return gear.getItem() instanceof RevealingGear revealing && revealing.reveals(gear);
    }

    /** The headgear that holds a lens for this wearer: on the head, or else in a Curios slot; empty for none. The very stack that is worn. */
    public static ItemStack gear(LivingEntity wearer) {
        ItemStack head = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (takes(head)) {
            return head;
        }
        return CuriosApi.getCuriosInventory(wearer).resolve().flatMap(curios -> curios.findFirstCurio(WornLens::takes)).map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }

    /** The lens in the headgear, a copy; empty for none. */
    public static ItemStack in(ItemStack gear) {
        CompoundTag tag = gear.getTag();
        return tag != null && tag.contains(TAG, Tag.TAG_COMPOUND) ? ItemStack.of(tag.getCompound(TAG)) : ItemStack.EMPTY;
    }

    /** Sets the lens; an empty stack takes it out. */
    public static void put(ItemStack gear, ItemStack lens) {
        if (lens.isEmpty()) {
            gear.removeTagKey(TAG);
        } else {
            gear.getOrCreateTag().put(TAG, lens.save(new CompoundTag()));
        }
    }

    /** The lens somebody looks through, or null. */
    @Nullable
    public static Lens worn(LivingEntity wearer) {
        return Lens.of(in(gear(wearer)));
    }
}
