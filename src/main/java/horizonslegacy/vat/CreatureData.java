package horizonslegacy.vat;

import horizonslegacy.HorizonsLegacy;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A living creature as data: in the vat, in a jar, in a drop of blood. */
public final class CreatureData {
    private static final Set<String> UNSEEN = Set.of("Items", "Inventory", "Offers", "Gossips", "DeathLootTable", "DeathLootTableSeed", "Brain", "ForgeData",
            "ForgeCaps", "Passengers");

    private CreatureData() {
    }

    /** Everything about a creature, with its kind under "id". */
    public static CompoundTag save(LivingEntity creature) {
        CompoundTag data = new CompoundTag();
        data.putString("id", EntityType.getKey(creature.getType()).toString());
        return creature.saveWithoutId(data);
    }

    /** The creature of saved data, not in the world yet; null when its kind is unknown or no creature, or its data cannot be read. */
    @Nullable
    public static LivingEntity create(CompoundTag data, Level level) {
        try {
            if (!(EntityType.create(data, level).orElse(null) instanceof LivingEntity living) || living instanceof Player) {
                return null;
            }
            if (data.contains("Health", Tag.TAG_ANY_NUMERIC)) {
                // a tame wolf is made whole as it is read
                living.setHealth(data.getFloat("Health"));
            }
            return living;
        } catch (RuntimeException broken) {
            HorizonsLegacy.LOGGER.warn("The data of a creature cannot be read: {}", data.getString("id"), broken);
            return null;
        }
    }

    /** What may be told to those who see the creature: how it looks and what it was infused with, not what it carries and remembers. */
    public static CompoundTag shown(CompoundTag data) {
        CompoundTag shown = new CompoundTag();
        for (String key : data.getAllKeys()) {
            if (!UNSEEN.contains(key)) {
                shown.put(key, data.get(key).copy());
            }
        }
        keepInfusions(data, shown);
        return shown;
    }

    /** Leaves of all that mods attached to the creature only its infusions. */
    private static void keepInfusions(CompoundTag from, CompoundTag to) {
        String own = VatCapabilities.CREATURE_ID.toString();
        CompoundTag attached = from.getCompound("ForgeCaps");
        to.remove("ForgeData");
        to.remove("ForgeCaps");
        if (attached.contains(own, Tag.TAG_COMPOUND)) {
            CompoundTag kept = new CompoundTag();
            kept.put(own, attached.getCompound(own).copy());
            to.put("ForgeCaps", kept);
        }
    }

    /** Takes out what makes the creature this one and no other, so that what is made of the data is another of its like. */
    public static CompoundTag anonymous(CompoundTag data) {
        CompoundTag other = data.copy();
        for (String own : new String[] {"UUID", "Passengers", "Leash", "Items", "ArmorItems", "HandItems", "ArmorItem", "SaddleItem", "DecorItem",
                "ChestedHorse", "Saddle", "Inventory", "Fire", "PortalCooldown", "DeathLootTable", "HurtTime", "DeathTime", "ActiveEffects", "Pos",
                "Motion"}) {
            other.remove(own);
        }
        // other mods may keep things in what they attach
        keepInfusions(data, other);
        return other;
    }
}
