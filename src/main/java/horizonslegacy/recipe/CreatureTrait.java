package horizonslegacy.recipe;

import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * What an infusion in the vat can add to a living creature that stays what it is. The infusions and their numbers are
 * Thaumic Horizons' (Kentington).
 */
public enum CreatureTrait {
    QUICKSILVER_LIMBS(() -> Attributes.MOVEMENT_SPEED, 0.3),
    THAUMIUM_CLAWS(() -> Attributes.ATTACK_DAMAGE, 2),
    AWAKENED_BLOOD,
    DIAMONDFLESH,
    ENDERHEART,
    SHOCK_SKIN,
    INSTILLED_LOYALTY,
    RUNIC_HIDE,
    ELDRITCH_FANGS(() -> Attributes.ATTACK_DAMAGE, 1),
    PORTABILITY;

    private final String id = name().toLowerCase(Locale.ROOT);
    @Nullable
    private final Supplier<Attribute> attribute;
    private final double bonus;

    CreatureTrait() {
        this(null, 0);
    }

    CreatureTrait(@Nullable Supplier<Attribute> attribute, double bonus) {
        this.attribute = attribute;
        this.bonus = bonus;
    }

    /** The name saved on the creature and written in recipes. */
    public String id() {
        return id;
    }

    /** The attribute the trait raises for good, or null. A creature may lack it. */
    @Nullable
    public Attribute attribute() {
        return attribute == null ? null : attribute.get();
    }

    /** The share of the attribute's base value the trait adds: 0.3 is 30% more, 2 is three times as much. */
    public double attributeBonus() {
        return bonus;
    }

    public Component displayName() {
        return Component.translatable("creature_infusion.horizonslegacy." + id);
    }

    /** The trait of a saved name, or null for a name this version does not know. */
    @Nullable
    public static CreatureTrait byId(String id) {
        for (CreatureTrait trait : values()) {
            if (trait.id.equals(id)) {
                return trait;
            }
        }
        return null;
    }
}
