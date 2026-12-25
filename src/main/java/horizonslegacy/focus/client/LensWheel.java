package horizonslegacy.focus.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.focus.lens.Lens;
import horizonslegacy.focus.lens.LensChange;
import horizonslegacy.focus.lens.WornLens;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;
import thaumiclegacy.api.LegacyTextures;

/**
 * The wheel of the carried lenses, open while its key is held: the pointer is free, the player walks on, and the lens under the pointer goes
 * into the headgear when the key is let go or the button pressed. The key while sneaking takes the lens out.
 */
final class LensWheel {
    static final KeyMapping KEY = new KeyMapping("key.horizonslegacy.change_lens", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V,
            "key.categories.horizonslegacy");
    /** Milliseconds until it is wide open. */
    private static final float OPENS = 100;
    private static final float GROWS = 200;
    private static final float GROWN = 1.3f;
    private static final int NEAR = 10;

    private static boolean pressed;
    private static boolean open;
    private static List<ItemStack> lenses = List.of();
    private static ItemStack current = ItemStack.EMPTY;
    private static float[] scales = {};
    private static float width;
    private static int hovered = -1;
    private static long drawnAt;

    private LensWheel() {
    }

    static void tick(@Nullable LocalPlayer player) {
        boolean down = player != null && KEY.isDown();
        if (down && !pressed && !player.isSpectator()) {
            press(player);
        } else if (!down && pressed) {
            release();
        }
        pressed = down;
        if (open && Minecraft.getInstance().screen != null) {
            open = false;
        }
    }

    private static void press(LocalPlayer player) {
        ItemStack gear = WornLens.gear(player);
        if (gear.isEmpty()) {
            return;
        }
        if (player.isShiftKeyDown()) {
            HorizonsNetwork.toServer(new LensChange.Wanted(null));
            return;
        }
        List<ItemStack> carried = LensChange.carried(player);
        if (carried.isEmpty()) {
            return;
        }
        lenses = carried;
        current = WornLens.in(gear);
        scales = new float[carried.size()];
        Arrays.fill(scales, 1f);
        hovered = -1;
        open = true;
        drawnAt = Util.getMillis();
        Minecraft.getInstance().mouseHandler.releaseMouse();
    }

    private static void release() {
        if (Minecraft.getInstance().player == null) {
            open = false; // the world is gone, and with it whom to tell
        } else if (open) {
            choose();
        }
    }

    /** Closes the wheel; the lens under the pointer goes in. */
    private static void choose() {
        open = false;
        if (hovered >= 0) {
            HorizonsNetwork.toServer(new LensChange.Wanted(Lens.of(lenses.get(hovered))));
        }
        if (Minecraft.getInstance().screen == null) {
            Minecraft.getInstance().mouseHandler.grabMouse();
        }
    }

    /** While the wheel is open the buttons are the wheel's. */
    static void button(InputEvent.MouseButton.Pre event) {
        if (open && Minecraft.getInstance().screen == null) {
            event.setCanceled(true);
            if (event.getAction() == GLFW.GLFW_PRESS && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && hovered >= 0) {
                choose();
            }
        }
    }

    static void draw(ForgeGui gui, GuiGraphics graphics, float partial, int screenWidth, int screenHeight) {
        Minecraft game = Minecraft.getInstance();
        long now = Util.getMillis();
        float passed = Math.min(100, now - drawnAt);
        drawnAt = now;
        width = Mth.clamp(width + (open ? passed : -passed) / OPENS, 0, 1);
        if (width <= 0 || game.player == null || lenses.isEmpty()) {
            return;
        }
        int mouseX = (int) (game.mouseHandler.xpos() * screenWidth / game.getWindow().getScreenWidth()) - screenWidth / 2;
        int mouseY = (int) (game.mouseHandler.ypos() * screenHeight / game.getWindow().getScreenHeight()) - screenHeight / 2;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(screenWidth / 2f, screenHeight / 2f, 0);
        float radius = 16 + lenses.size() * 2.5f;
        float turn = (game.player.tickCount + partial) % 720 / 2;
        ring(graphics, LegacyTextures.RADIAL, radius * 2.75f * width, turn);
        ring(graphics, LegacyTextures.RADIAL_GLOW, radius * 2.55f * width, -turn);
        ItemStack told = ItemStack.EMPTY;
        if (!current.isEmpty()) {
            graphics.renderItem(current, -8, -8);
            told = near(mouseX, mouseY, 0, 0) ? current : told;
        }
        pose.scale(width, width, 1);
        int over = -1;
        for (int i = 0; i < lenses.size(); i++) {
            float angle = (360f * i / lenses.size() - 90 * width) * Mth.DEG_TO_RAD;
            float x = Mth.cos(angle) * radius;
            float y = Mth.sin(angle) * radius;
            boolean here = open && near(mouseX, mouseY, x, y);
            scales[i] = Mth.clamp(scales[i] + (here ? passed : -passed) / GROWS, 1, GROWN);
            pose.pushPose();
            pose.translate(x, y, 100);
            pose.scale(scales[i], scales[i], 1);
            graphics.renderItem(lenses.get(i), -8, -8);
            pose.popPose();
            if (here) {
                over = i;
                told = lenses.get(i);
            }
        }
        hovered = over;
        pose.popPose();
        if (!told.isEmpty()) {
            graphics.renderComponentTooltip(game.font, Screen.getTooltipFromItem(game, told), screenWidth / 2 - 4, screenHeight / 2 + 32);
        }
    }

    private static boolean near(int mouseX, int mouseY, float x, float y) {
        return Math.abs(mouseX - x) <= NEAR && Math.abs(mouseY - y) <= NEAR;
    }

    private static void ring(GuiGraphics graphics, ResourceLocation picture, float size, float turn) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale(size / 256, size / 256, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(0.5f, 0.5f, 0.5f, 0.5f);
        graphics.blit(picture, -128, -128, 0, 0, 256, 256, 256, 256);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        pose.popPose();
    }
}
