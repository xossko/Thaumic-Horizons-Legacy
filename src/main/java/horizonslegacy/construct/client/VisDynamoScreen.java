package horizonslegacy.construct.client;

import com.mojang.blaze3d.systems.RenderSystem;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.construct.VisDynamoBlockEntity;
import horizonslegacy.construct.VisDynamoMenu;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Inventory;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;

/** The vis dynamo's six switches: the symbol of each primal, dark while it is off (Thaumic Horizons' GuiVisDynamo). */
final class VisDynamoScreen extends AbstractContainerScreen<VisDynamoMenu> {
    private static final ResourceLocation PICTURE = HorizonsLegacy.id("textures/gui/guidynamo.png");
    /** Where the primals' symbols lie, in the order of the menu's buttons. */
    private static final int[][] SPOTS = {{11, 12}, {83, 11}, {11, 45}, {83, 45}, {11, 78}, {83, 78}};
    private static final int SYMBOL = 16;
    /** The flash under the mouse at a click: so many steps of the sparkle sheet, two cells of 16 x 16 each. */
    private static final int FLASH_STEPS = 8;
    private static final int FLASH_MILLIS = 30;

    private long flashStart = Long.MIN_VALUE / 2;
    private int flashX;
    private int flashY;
    private int flashColour;

    VisDynamoScreen(VisDynamoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 111;
        imageHeight = 104;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        int primal = under(mouseX, mouseY);
        if (primal >= 0) {
            ThaumicLegacyApi.clientAspects().tooltip(graphics, VisDynamoBlockEntity.PRIMALS.get(primal), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        graphics.blit(PICTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    /** The symbols and the flash; the original names nothing here. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        for (int i = 0; i < SPOTS.length; i++) {
            Aspect primal = VisDynamoBlockEntity.PRIMALS.get(i);
            if (menu.on(i)) {
                ThaumicLegacyApi.clientAspects().draw(graphics, primal, SPOTS[i][0], SPOTS[i][1], 0);
            } else {
                graphics.setColor(0.1f, 0.1f, 0.1f, 0.8f);
                graphics.blit(primal.texture(), SPOTS[i][0], SPOTS[i][1], 0, 0, SYMBOL, SYMBOL, SYMBOL, SYMBOL);
            }
            graphics.setColor(1f, 1f, 1f, 1f);
        }
        long step = (Util.getMillis() - flashStart) / FLASH_MILLIS;
        if (step < FLASH_STEPS) {
            int cell = Math.floorMod(8 + 2 * (FLASH_STEPS - 1 - (int) step), 16);
            RenderSystem.enableBlend();
            graphics.setColor(FastColor.ARGB32.red(flashColour) / 255f, FastColor.ARGB32.green(flashColour) / 255f, FastColor.ARGB32.blue(flashColour) / 255f, 1f);
            graphics.blit(LegacyTextures.PARTICLES, flashX, flashY, cell * SYMBOL, 8 * SYMBOL, SYMBOL, SYMBOL, 16 * SYMBOL, 16 * SYMBOL);
            graphics.setColor(1f, 1f, 1f, 1f);
        }
    }

    /** The primal whose symbol lies there, or -1. */
    private int under(double mouseX, double mouseY) {
        for (int i = 0; i < SPOTS.length; i++) {
            if (isHovering(SPOTS[i][0], SPOTS[i][1], SYMBOL, SYMBOL, mouseX, mouseY)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int primal = under(mouseX, mouseY);
        if (primal < 0 || !menu.clickMenuButton(minecraft.player, primal)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, primal);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(LegacyIds.Sounds.HHOFF),
                1f + minecraft.level.random.nextFloat() * 0.1f, 0.2f));
        flashStart = Util.getMillis();
        flashX = (int) mouseX - leftPos - SYMBOL / 2;
        flashY = (int) mouseY - topPos - SYMBOL / 2;
        flashColour = VisDynamoBlockEntity.PRIMALS.get(primal).colour();
        return true;
    }
}
