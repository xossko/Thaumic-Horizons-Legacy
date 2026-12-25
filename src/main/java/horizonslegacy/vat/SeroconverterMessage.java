package horizonslegacy.vat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;

/** A click on the seroconverter's screen: an aspect chosen or dropped, or one of the two switches. */
public record SeroconverterMessage(Click click, String aspect) {
    /** What was clicked. */
    public enum Click {
        CHOOSE, DROP, ONCE, ALWAYS
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(click);
        buffer.writeUtf(aspect, 64);
    }

    static SeroconverterMessage read(FriendlyByteBuf buffer) {
        return new SeroconverterMessage(buffer.readEnum(Click.class), buffer.readUtf(64));
    }

    /** On the server: only for the seroconverter whose screen the player has open, and only with aspects they know. */
    void obey(ServerPlayer player) {
        if (!(player.containerMenu instanceof SeroconverterMenu menu) || !menu.stillValid(player)) {
            return;
        }
        SeroconverterBlockEntity seroconverter = menu.seroconverter();
        Aspect named = aspect.isEmpty() ? null : Aspects.fromSave(aspect);
        switch (click) {
            case CHOOSE -> {
                if (named != null && ThaumicLegacyApi.aspects().discovered(player, named)) {
                    seroconverter.choose(named);
                }
            }
            case DROP -> {
                if (named != null) {
                    seroconverter.drop(named);
                }
            }
            case ONCE -> toggle(seroconverter, SeroconverterBlockEntity.Mode.ONCE);
            case ALWAYS -> toggle(seroconverter, SeroconverterBlockEntity.Mode.ALWAYS);
        }
    }

    private static void toggle(SeroconverterBlockEntity seroconverter, SeroconverterBlockEntity.Mode mode) {
        seroconverter.setMode(seroconverter.mode() == mode ? SeroconverterBlockEntity.Mode.OFF : mode);
    }
}
