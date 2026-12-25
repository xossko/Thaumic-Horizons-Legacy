package horizonslegacy.vat;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

/** Making one creature of another. */
public final class InfusedCreatures {
    /** Of a steed's slots; the saddle's comes before it, those of a chest after it. */
    private static final int ARMOUR_SLOT = 1;

    private InfusedCreatures() {
    }

    /**
     * A creature of another kind that takes over all the former one saves: its id, name, age, tamer, saddle, coat, infusions, what other
     * mods attached to it, and the same share of its health. Its strength is that of its new kind; only horses, which are born with a
     * health, a speed and a leap of their own, keep theirs. It never despawns. It is not in the world, and the former one is left as it
     * is: the caller puts the one in the place of the other. Null when another mod forbids the change or no such creature can be made.
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public static Mob remade(ServerLevel level, LivingEntity former, EntityType<?> type) {
        if (!(type.create(level) instanceof Mob made)) {
            return null;
        }
        EntityType<? extends Mob> kind = (EntityType<? extends Mob>) type;
        if (!ForgeEventFactory.canLivingConvert(former, kind, timer -> { })) {
            return null;
        }
        float health = former.getHealth() / former.getMaxHealth();
        CompoundTag saved = former.saveWithoutId(new CompoundTag());
        saved.remove("Passengers");
        if (!(former instanceof AbstractHorse && made instanceof AbstractHorse)) {
            giveStrength(saved, kind);
        }
        made.load(saved);
        if (made instanceof InfusedCreature infused) {
            infused.infusedFrom(former);
        }
        CreatureInfusions.applyAttributes(made);
        made.setHealth(Math.max(1f, health * made.getMaxHealth()));
        made.setPersistenceRequired();
        ForgeEventFactory.onLivingConvert(former, made);
        return made;
    }

    /**
     * What a steed carried and has no place for in its new kind: the chest of a donkey with all in it, the armour of a horse that wears none
     * any more, which is taken off it.
     */
    static List<ItemStack> outgrown(LivingEntity former, LivingEntity made) {
        List<ItemStack> gear = new ArrayList<>();
        if (former instanceof AbstractChestedHorse carrier && carrier.hasChest() && !(made instanceof AbstractChestedHorse)) {
            gear.add(new ItemStack(Items.CHEST));
            carrier.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(bags -> {
                for (int slot = ARMOUR_SLOT + 1; slot < bags.getSlots(); slot++) {
                    gear.add(bags.getStackInSlot(slot).copy());
                }
            });
        }
        if (made instanceof AbstractHorse steed && !steed.canWearArmor()) {
            steed.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(bags -> gear.add(bags.extractItem(ARMOUR_SLOT, 1, false)));
        }
        gear.removeIf(ItemStack::isEmpty);
        return gear;
    }

    /** Puts a kind's own attributes into the saved ones; what raised or lowered them stays. */
    private static void giveStrength(CompoundTag saved, EntityType<? extends LivingEntity> kind) {
        AttributeSupplier own = DefaultAttributes.getSupplier(kind);
        for (Tag each : saved.getList("Attributes", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) each;
            ResourceLocation name = ResourceLocation.tryParse(entry.getString("Name"));
            Attribute attribute = name == null ? null : ForgeRegistries.ATTRIBUTES.getValue(name);
            if (attribute != null && own.hasAttribute(attribute)) {
                entry.putDouble("Base", own.getBaseValue(attribute));
            }
        }
    }
}
