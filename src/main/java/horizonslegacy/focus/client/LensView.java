package horizonslegacy.focus.client;

import horizonslegacy.focus.lens.Lens;
import horizonslegacy.focus.lens.WornLens;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

/** Which lens the client's own player looks through, and what the lenses of fire and of water do to their sight. */
final class LensView {
    private static final float CLEAR = 192;
    @Nullable
    private static Lens worn;
    /** The night sight of a lens: this client's alone, the server knows nothing of it. */
    @Nullable
    private static MobEffectInstance sight;

    private LensView() {
    }

    /** The lens worn in this tick, or null. */
    @Nullable
    static Lens worn() {
        return worn;
    }

    static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        worn = player == null ? null : WornLens.worn(player);
        if (player != null) {
            see(player);
        }
        EvanescentView.tick(player, worn == Lens.EVANESCENT);
        ScholarsView.tick(player, worn == Lens.SCHOLARS);
        LensWheel.tick(player);
    }

    /** Night sight for the lens that gives it where the eyes are, beside the player's own, which it never touches. */
    private static void see(LocalPlayer player) {
        boolean wanted = worn == (player.isEyeInFluidType(ForgeMod.WATER_TYPE.get()) ? Lens.ECHO : Lens.ILLUMINE);
        MobEffectInstance has = player.getEffect(MobEffects.NIGHT_VISION);
        if (wanted && has == null) {
            sight = new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false);
            player.getActiveEffectsMap().put(MobEffects.NIGHT_VISION, sight);
        } else if (!wanted && has != null && has == sight) {
            player.getActiveEffectsMap().remove(MobEffects.NIGHT_VISION);
            sight = null;
        }
    }

    /** The lens of water: nothing swims before the eyes. */
    static void overlay(RenderBlockScreenEffectEvent event) {
        if (worn == Lens.ECHO && event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER) {
            event.setCanceled(true);
        }
    }

    /** The lens of water: the murk draws back. */
    static void fog(ViewportEvent.RenderFog event) {
        if (worn == Lens.ECHO && event.getType() == FogType.WATER) {
            event.setNearPlaneDistance(0);
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), CLEAR));
            event.setCanceled(true);
        }
    }

    /** Headgear names its lens under its own name. */
    static void tooltip(ItemTooltipEvent event) {
        ItemStack lens = WornLens.in(event.getItemStack());
        if (!lens.isEmpty()) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()), lens.getHoverName().copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
    }
}
