package horizonslegacy.vat;

import horizonslegacy.recipe.SelfTrait;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;

/** A player pressed the key of one of their body's infusions. */
public record BodyKeyMessage(SelfTrait trait) {
    void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(trait);
    }

    static BodyKeyMessage read(FriendlyByteBuf buffer) {
        return new BodyKeyMessage(buffer.readEnum(SelfTrait.class));
    }

    /** On the server: only a trait the player has does anything. */
    void obey(ServerPlayer player) {
        SelfInfusions infusions = SelfInfusions.of(player);
        if (infusions == null || !infusions.has(trait) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        switch (trait) {
            case MORPHIC_FINGERS -> {
                if (player.containerMenu == player.inventoryMenu) {
                    NetworkHooks.openScreen(player, new SimpleMenuProvider((window, inventory, opener) -> new MorphicFingersMenu(window, inventory),
                            Component.translatable("container.horizonslegacy.morphic_fingers")));
                }
            }
            case SPIDER_CLIMB -> {
                infusions.setClimbOff(!infusions.climbOff());
                tell(player, "spider_climb", infusions.climbOff());
                SelfInfusions.sync(player);
            }
            case CHAMELEON_SKIN -> {
                infusions.setSkinOff(!infusions.skinOff());
                tell(player, "chameleon_skin", infusions.skinOff());
                SelfTraitEvents.applyEffects(player, infusions);
                SelfInfusions.sync(player);
            }
            default -> {
            }
        }
    }

    private static void tell(ServerPlayer player, String what, boolean off) {
        player.displayClientMessage(Component.translatable("message.horizonslegacy." + what + (off ? ".disabled" : ".enabled"))
                .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY), false);
    }
}
