package horizonslegacy.recipe;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

/** What an infusion can change in the player's own body. The infusions are Thaumic Horizons' (Kentington). */
public enum SelfTrait {
    QUICKSILVER_LIMBS,
    MORPHIC_FINGERS,
    AWAKENED_BLOOD,
    DIAMONDFLESH,
    SILVERWOOD_HEART,
    SYNTHSKIN,
    AMPHIBIOUS_BREATH,
    WARPED_TUMOR,
    SPIDER_CLIMB,
    CHAMELEON_SKIN;

    private final String id = name().toLowerCase(Locale.ROOT);

    /** The name saved on the player and written in recipes. */
    public String id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("self_infusion.horizonslegacy." + id);
    }

    /** The trait of a saved name, or null for a name this version does not know. */
    @Nullable
    public static SelfTrait byId(String id) {
        for (SelfTrait trait : values()) {
            if (trait.id.equals(id)) {
                return trait;
            }
        }
        return null;
    }
}
