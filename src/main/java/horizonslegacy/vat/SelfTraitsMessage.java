package horizonslegacy.vat;

import horizonslegacy.recipe.SelfTrait;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;

/** Tells a client what a player it sees, or its own, was infused with and which of it is switched off. */
public record SelfTraitsMessage(int player, Set<SelfTrait> traits, boolean climbOff, boolean skinOff) {
    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(player);
        buffer.writeEnumSet(traits.isEmpty() ? EnumSet.noneOf(SelfTrait.class) : EnumSet.copyOf(traits), SelfTrait.class);
        buffer.writeBoolean(climbOff);
        buffer.writeBoolean(skinOff);
    }

    static SelfTraitsMessage read(FriendlyByteBuf buffer) {
        return new SelfTraitsMessage(buffer.readVarInt(), buffer.readEnumSet(SelfTrait.class), buffer.readBoolean(), buffer.readBoolean());
    }
}
