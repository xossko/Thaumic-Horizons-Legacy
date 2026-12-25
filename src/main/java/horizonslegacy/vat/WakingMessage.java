package horizonslegacy.vat;

import net.minecraft.network.FriendlyByteBuf;

/** Tells a client that its player has just opened their eyes in a new body. */
public record WakingMessage() {
    void write(FriendlyByteBuf buffer) {
    }

    static WakingMessage read(FriendlyByteBuf buffer) {
        return new WakingMessage();
    }
}
