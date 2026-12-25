package horizonslegacy.vat.client;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.MorphicFingersMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.WandService;

/** The worktable that morphic fingers are, with the six primal aspects round its grid (Thaumic Horizons' GuiFingers). */
public final class MorphicFingersScreen extends PictureScreen<MorphicFingersMenu> {
    /** The primal aspects and the middles of their rings. */
    private static final List<String> PRIMALS = List.of("aer", "terra", "ignis", "aqua", "ordo", "perditio");
    private static final int[][] RINGS = {{72, 21}, {24, 43}, {24, 102}, {72, 124}, {120, 102}, {120, 43}};
    private static final int WARNING = 15625838;
    private static final float DIM = 0.33f;

    MorphicFingersScreen(MorphicFingersMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, HorizonsLegacy.id("textures/gui/guifingers.png"), 190, 234);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        AspectList price = menu.arcanePrice();
        ItemStack made = menu.arcaneResult();
        if (price == null || made == null || minecraft == null || minecraft.player == null) {
            return;
        }
        WandService wands = ThaumicLegacyApi.wands();
        ItemStack wand = menu.wand();
        for (int i = 0; i < PRIMALS.size(); i++) {
            Aspect primal = Aspects.get(PRIMALS.get(i));
            int centivis = price.get(primal);
            if (centivis <= 0) {
                continue;
            }
            int x = leftPos + RINGS[i][0] - 8;
            int y = topPos + RINGS[i][1] - 8;
            boolean paid = false;
            if (wands.isWand(wand)) {
                centivis = centivis * wands.costPercent(wand, primal, minecraft.player, true) / 100;
                paid = centivis <= wands.vis(wand, primal);
            }
            if (paid) {
                ThaumicLegacyApi.clientAspects().draw(graphics, primal, x, y, Mth.ceil(centivis / 100f));
            } else {
                float beat = Mth.sin((minecraft.player.tickCount + partialTick + i * 10) / 2f) * 0.2f + 0.3f;
                Symbols.tinted(graphics, primal.texture(), x, y, primal.colour(), beat);
            }
        }
        if (wands.isWand(wand) && !menu.isPaid()) {
            // what it would be, dark, until the wand can pay for it
            graphics.renderFakeItem(made, leftPos + 160, topPos + 64);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(leftPos + 160, topPos + 64, leftPos + 176, topPos + 80, (int) ((1 - DIM) * 255) << 24);
            graphics.pose().popPose();
            Component warning = Component.translatable("container.horizonslegacy.morphic_fingers.poor");
            graphics.pose().pushPose();
            graphics.pose().translate(leftPos + 168, topPos + 46, 0);
            graphics.pose().scale(0.5f, 0.5f, 1f);
            graphics.drawString(font, warning, -font.width(warning) / 2, 0, WARNING, false);
            graphics.pose().popPose();
        }
    }
}
