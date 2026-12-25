package horizonslegacy.vat;

import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.recipe.CreatureTrait;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.util.INBTSerializable;
import thaumiclegacy.api.aspect.AspectList;

/**
 * What a creature was infused with, for good: its traits, the essentia all its infusions took (a clone of it takes as much), and for a loyal
 * one its owner. Saved with the creature; the traits are known to every client that sees it. (The creature's half of Thaumic Horizons'
 * EntityInfusionProperties.)
 */
public final class CreatureInfusions implements INBTSerializable<CompoundTag> {
    /** Blows a runic hide takes before its bearer is hurt. */
    static final int FULL_CHARGE = 6;

    private final Set<CreatureTrait> traits = EnumSet.noneOf(CreatureTrait.class);
    private AspectList costs = new AspectList();
    @Nullable
    private UUID owner;
    private boolean waiting;
    private int charge = FULL_CHARGE;

    /** The infusions of a creature; null for a player, and for a creature that is no longer in the game. */
    @Nullable
    public static CreatureInfusions of(LivingEntity creature) {
        return creature.getCapability(VatCapabilities.CREATURE).orElse(null);
    }

    public static boolean has(Entity creature, CreatureTrait trait) {
        if (!(creature instanceof LivingEntity living)) {
            return false;
        }
        CreatureInfusions infusions = of(living);
        return infusions != null && infusions.has(trait);
    }

    public boolean has(CreatureTrait trait) {
        return traits.contains(trait);
    }

    public Set<CreatureTrait> traits() {
        return java.util.Collections.unmodifiableSet(traits);
    }

    /** Gives a creature a trait it does not have; `owner` is whom it obeys if the trait is loyalty. */
    public static boolean add(LivingEntity creature, CreatureTrait trait, @Nullable UUID owner) {
        CreatureInfusions infusions = of(creature);
        if (infusions == null || !infusions.traits.add(trait)) {
            return false;
        }
        applyAttributes(creature);
        if (trait == CreatureTrait.INSTILLED_LOYALTY) {
            infusions.owner = owner;
            infusions.waiting = false;
            LoyalMind.instil(creature);
        } else if (trait == CreatureTrait.RUNIC_HIDE) {
            infusions.charge = FULL_CHARGE;
        }
        sync(creature);
        return true;
    }

    /** Raises the attributes its traits raise; may be called again on the same creature. */
    static void applyAttributes(LivingEntity creature) {
        CreatureInfusions infusions = of(creature);
        if (infusions == null) {
            return;
        }
        for (CreatureTrait trait : infusions.traits) {
            AttributeInstance attribute = trait.attribute() == null ? null : creature.getAttribute(trait.attribute());
            if (attribute != null) {
                UUID id = UUID.nameUUIDFromBytes(("horizonslegacy:creature_infusion/" + trait.id()).getBytes(StandardCharsets.UTF_8));
                attribute.removeModifier(id);
                attribute.addPermanentModifier(new AttributeModifier(id, "Infusion: " + trait.id(), trait.attributeBonus(), AttributeModifier.Operation.MULTIPLY_BASE));
            }
        }
    }

    // ---- what its infusions cost ----

    public AspectList costs() {
        return new AspectList(costs);
    }

    public void addCosts(AspectList spent) {
        costs.add(spent);
    }

    /** What the infusions of a creature saved as data cost. */
    static AspectList costsOf(CompoundTag creature) {
        return AspectList.load(creature.getCompound("ForgeCaps").getCompound(VatCapabilities.CREATURE_ID.toString()).getList("costs", Tag.TAG_COMPOUND));
    }

    // ---- loyalty ----

    @Nullable
    public UUID owner() {
        return owner;
    }

    public boolean isWaiting() {
        return waiting;
    }

    public void setWaiting(boolean waiting) {
        this.waiting = waiting;
    }

    // ---- the runic hide ----

    int charge() {
        return charge;
    }

    void setCharge(int charge) {
        this.charge = Math.max(0, Math.min(FULL_CHARGE, charge));
    }

    // ---- saving and showing ----

    /** Tells the traits to everyone who sees the creature. */
    public static void sync(LivingEntity creature) {
        CreatureInfusions infusions = of(creature);
        if (infusions != null && !creature.level().isClientSide && creature.isAddedToWorld()) {
            HorizonsNetwork.toWatchers(creature, new CreatureTraitsMessage(creature.getId(), infusions.traits));
        }
    }

    /** On a client: the traits as the server tells them. */
    public void show(Set<CreatureTrait> told) {
        traits.clear();
        traits.addAll(told);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (!traits.isEmpty()) {
            ListTag names = new ListTag();
            traits.forEach(trait -> names.add(StringTag.valueOf(trait.id())));
            tag.put("traits", names);
            tag.putInt("charge", charge);
            tag.putBoolean("waiting", waiting);
        }
        if (!costs.isEmpty()) {
            tag.put("costs", costs.save());
        }
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        traits.clear();
        for (Tag name : tag.getList("traits", Tag.TAG_STRING)) {
            CreatureTrait trait = CreatureTrait.byId(name.getAsString());
            if (trait != null) {
                traits.add(trait);
            }
        }
        charge = tag.contains("charge") ? tag.getInt("charge") : FULL_CHARGE;
        waiting = tag.getBoolean("waiting");
        costs = AspectList.load(tag.getList("costs", Tag.TAG_COMPOUND));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
