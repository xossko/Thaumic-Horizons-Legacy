package horizonslegacy.vat;

import horizonslegacy.recipe.CreatureTrait;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;

/** Tells a client what a creature it sees was infused with. */
public record CreatureTraitsMessage(int creature, Set<CreatureTrait> traits) {
    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(creature);
        buffer.writeEnumSet(traits.isEmpty() ? EnumSet.noneOf(CreatureTrait.class) : EnumSet.copyOf(traits), CreatureTrait.class);
    }

    static CreatureTraitsMessage read(FriendlyByteBuf buffer) {
        return new CreatureTraitsMessage(buffer.readVarInt(), buffer.readEnumSet(CreatureTrait.class));
    }
}
