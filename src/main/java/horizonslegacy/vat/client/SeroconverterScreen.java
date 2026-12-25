package horizonslegacy.vat.client;

import com.mojang.blaze3d.systems.RenderSystem;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.vat.BloodAlchemy;
import horizonslegacy.vat.SeroconverterBlockEntity;
import horizonslegacy.vat.SeroconverterMenu;
import horizonslegacy.vat.SeroconverterMessage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/**
 * The seroconverter's screen: the aspects one knows, those chosen for the blood, and two drawers at its side with the effects of the mixture
 * and of the aspect under the mouse (Thaumic Horizons' GuiBloodInfuser).
 */
public final class SeroconverterScreen extends PictureScreen<SeroconverterMenu> {
    /** Aspects shown at once, two in a column. */
    private static final int SHOWN = 16;
    private static final int COLUMN = 2;
    private static final int FLASH = 4;
    private static final int NOT_YET = 0x1A1A1A;
    private static final int UNKNOWN = 0x404040;

    private final Drawer mixture = new Drawer(25, 41, 152);
    private final Drawer single = new Drawer(69, 59, 194);
    private List<Aspect> known = List.of();
    private int first;
    /** The aspect whose effects the lower drawer shows. */
    @Nullable
    private Aspect pointed;
    private int flash;
    private int flashX;
    private int flashY;
    private int flashColour;

    /** An effect in a drawer and the number by it. */
    private record Shown(MobEffect effect, int number) {
    }

    /** A drawer that slides out of the right side. */
    private final class Drawer {
        private static final int SHUT = 2;
        private static final int OPEN = 38;
        private static final int STEP = 6;
        private final int y;
        private final int height;
        private final int v;
        private int out = SHUT;
        private int before = SHUT;

        private Drawer(int y, int height, int v) {
            this.y = y;
            this.height = height;
            this.v = v;
        }

        private void tick(boolean open) {
            before = out;
            out = Mth.clamp(out + (open ? STEP : -STEP), SHUT, OPEN);
        }

        private void draw(GuiGraphics graphics, float partialTick, List<Shown> effects) {
            int width = Math.round(Mth.lerp(partialTick, before, out));
            graphics.blit(picture, leftPos + 171, topPos + y, 215 - width, v, width, height);
            if (width < OPEN || minecraft == null) {
                return;
            }
            for (int i = 0; i < effects.size(); i++) {
                Shown shown = effects.get(i);
                int left = leftPos + 171 + 18 * (i % 2);
                int top = topPos + y + 3 + 18 * (i / 2);
                graphics.blit(left, top, 0, 18, 18, minecraft.getMobEffectTextures().get(shown.effect()));
                String number = Integer.toString(shown.number());
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 1);
                graphics.drawString(font, number, left + 18 - font.width(number), top + 10, 0xE0E0E0, true);
                graphics.pose().popPose();
            }
        }

        private void tooltip(GuiGraphics graphics, int mouseX, int mouseY, List<Shown> effects) {
            for (int i = 0; out == OPEN && i < effects.size(); i++) {
                if (isOver(171 + 18 * (i % 2), y + 3 + 18 * (i / 2), 18, 18, mouseX, mouseY)) {
                    graphics.renderTooltip(font, effects.get(i).effect().getDisplayName(), mouseX, mouseY);
                }
            }
        }
    }

    SeroconverterScreen(SeroconverterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, HorizonsLegacy.id("textures/gui/guibloodinfuser.png"), 176, 219);
    }

    @Override
    protected void init() {
        super.init();
        known = Aspects.all().stream().filter(ClientKnowledge::knows).sorted(Comparator.comparing(Aspect::tag)).toList();
        first = Mth.clamp(first, 0, lastFirst());
    }

    private int lastFirst() {
        return Math.max(0, (known.size() + 1) / COLUMN * COLUMN - SHOWN);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        mixture.tick(!mixed().isEmpty());
        single.tick(pointed != null);
        flash = Math.max(0, flash - 1);
    }

    // ---- what is where ----

    /** The places its drawers take beside the window as far as they are out. */
    public List<Rect2i> drawers() {
        return Stream.of(mixture, single).map(drawer -> new Rect2i(leftPos + 171, topPos + drawer.y, drawer.out, drawer.height)).toList();
    }

    private static int knownX(int place) {
        return 14 + 18 * (place / COLUMN);
    }

    private static int knownY(int place) {
        return place % COLUMN == 0 ? 101 : 83;
    }

    private static int chosenX(int place) {
        return 54 + 17 * (place % 2);
    }

    private static int chosenY(int place) {
        return 12 + 17 * (place / 2);
    }

    /** The known aspect under the mouse, or null. */
    @Nullable
    private Aspect knownAt(double mouseX, double mouseY) {
        for (int place = 0; place < SHOWN && first + place < known.size(); place++) {
            if (isOver(knownX(place), knownY(place), 17, 17, mouseX, mouseY)) {
                return known.get(first + place);
            }
        }
        return null;
    }

    /** Every unit chosen, one after another. */
    private List<Aspect> chosen() {
        List<Aspect> units = new ArrayList<>();
        SeroconverterBlockEntity seroconverter = menu.seroconverter();
        if (seroconverter != null) {
            AspectList chosen = seroconverter.chosen();
            for (Aspect aspect : chosen.aspects()) {
                for (int i = 0; i < chosen.get(aspect); i++) {
                    units.add(aspect);
                }
            }
        }
        return units;
    }

    private List<Shown> mixed() {
        SeroconverterBlockEntity seroconverter = menu.seroconverter();
        List<Shown> effects = new ArrayList<>();
        if (seroconverter != null) {
            for (MobEffectInstance effect : BloodAlchemy.effects(seroconverter.chosen())) {
                effects.add(new Shown(effect.getEffect(), effect.getAmplifier() + 1));
            }
        }
        return effects;
    }

    private List<Shown> pointedEffects() {
        return pointed == null ? List.of() : BloodAlchemy.of(pointed).stream().map(lean -> new Shown(lean.effect(), lean.weight())).toList();
    }

    // ---- drawing ----

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        SeroconverterBlockEntity seroconverter = menu.seroconverter();
        if (seroconverter == null) {
            return;
        }
        Aspect under = knownAt(mouseX, mouseY);
        if (under != null) {
            pointed = under;
        } else if (isOver(110, 74, 50, 10, mouseX, mouseY)) {
            pointed = null;
        }
        mixture.draw(graphics, partialTick, mixed());
        single.draw(graphics, partialTick, pointedEffects());
        graphics.blit(picture, leftPos + 111, topPos + 75, 177, first > 0 ? 136 : 144, 24, 8);
        graphics.blit(picture, leftPos + 135, topPos + 75, 201, first < lastFirst() ? 136 : 144, 24, 8);
        if (seroconverter.mode() != SeroconverterBlockEntity.Mode.OFF) {
            graphics.blit(picture, leftPos + 38, topPos + (seroconverter.mode() == SeroconverterBlockEntity.Mode.ONCE ? 57 : 70), 178, 130, 6, 6);
        }
        for (int place = 0; place < SHOWN && first + place < known.size(); place++) {
            ThaumicLegacyApi.clientAspects().draw(graphics, known.get(first + place), leftPos + knownX(place), topPos + knownY(place), 0);
        }
        drawChosen(graphics, seroconverter.shownAspects());
        if (flash > 0) {
            drawFlash(graphics, partialTick);
        }
    }

    /** What is chosen is dark until it has been drawn, and what one does not know is a question mark. */
    private void drawChosen(GuiGraphics graphics, AspectList drawn) {
        AspectList before = new AspectList();
        List<Aspect> chosen = chosen();
        for (int place = 0; place < chosen.size(); place++) {
            Aspect aspect = chosen.get(place);
            before.add(aspect, 1);
            boolean there = drawn.get(aspect) >= before.get(aspect);
            int x = leftPos + chosenX(place);
            int y = topPos + chosenY(place);
            if (!ClientKnowledge.knows(aspect)) {
                Symbols.tinted(graphics, LegacyTextures.ASPECT_UNKNOWN, x, y, there ? aspect.colour() : UNKNOWN, 0.8f);
            } else if (there) {
                ThaumicLegacyApi.clientAspects().draw(graphics, aspect, x, y, 0);
            } else {
                Symbols.tinted(graphics, aspect.texture(), x, y, NOT_YET, 0.8f);
            }
        }
    }

    /** A sparkle where an aspect was clicked. */
    private void drawFlash(GuiGraphics graphics, float partialTick) {
        int frame = Mth.clamp((int) ((flash - partialTick) * 2), 0, 7);
        RenderSystem.enableBlend();
        graphics.setColor((flashColour >> 16 & 255) / 255f, (flashColour >> 8 & 255) / 255f, (flashColour & 255) / 255f, 1f);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 100);
        graphics.blit(ThaumicLegacyApi.clientLook().picture(LegacyTextures.PARTICLES), flashX - 8, flashY - 8, 16 * frame, 128, 16, 16, 256, 256);
        graphics.pose().popPose();
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        Aspect under = knownAt(mouseX, mouseY);
        List<Aspect> chosen = chosen();
        for (int place = 0; under == null && place < chosen.size(); place++) {
            if (isOver(chosenX(place), chosenY(place), 17, 17, mouseX, mouseY)) {
                under = chosen.get(place);
            }
        }
        if (under != null) {
            ThaumicLegacyApi.clientAspects().tooltip(graphics, under, mouseX, mouseY);
        }
        mixture.tooltip(graphics, mouseX, mouseY, mixed());
        single.tooltip(graphics, mouseX, mouseY, pointedEffects());
    }

    // ---- clicks ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && menu.getCarried().isEmpty() && clicked(mouseX, mouseY)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clicked(double mouseX, double mouseY) {
        if (isOver(38, 57, 7, 7, mouseX, mouseY)) {
            tell(SeroconverterMessage.Click.ONCE, "");
            return true;
        }
        if (isOver(38, 70, 7, 7, mouseX, mouseY)) {
            tell(SeroconverterMessage.Click.ALWAYS, "");
            return true;
        }
        if (isOver(111, 75, 24, 8, mouseX, mouseY)) {
            first = Math.max(0, first - COLUMN);
            return true;
        }
        if (isOver(135, 75, 24, 8, mouseX, mouseY)) {
            first = Math.min(lastFirst(), first + COLUMN);
            return true;
        }
        List<Aspect> chosen = chosen();
        Aspect under = knownAt(mouseX, mouseY);
        if (under != null) {
            if (chosen.size() < BloodAlchemy.MOST) {
                tell(SeroconverterMessage.Click.CHOOSE, under.tag());
                flash(under, mouseX, mouseY);
            }
            return true;
        }
        for (int place = 0; place < chosen.size(); place++) {
            if (isOver(chosenX(place), chosenY(place), 17, 17, mouseX, mouseY)) {
                tell(SeroconverterMessage.Click.DROP, chosen.get(place).tag());
                flash(chosen.get(place), mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double turn) {
        if (isOver(14, 75, 145, 44, mouseX, mouseY)) {
            first = Mth.clamp(first - COLUMN * (int) Math.signum(turn), 0, lastFirst());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, turn);
    }

    private static void tell(SeroconverterMessage.Click click, String aspect) {
        HorizonsNetwork.toServer(new SeroconverterMessage(click, aspect));
    }

    private void flash(Aspect aspect, double x, double y) {
        flash = FLASH;
        flashX = (int) x;
        flashY = (int) y;
        flashColour = aspect.colour();
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(LegacyIds.Sounds.HHOFF);
        if (sound != null && minecraft != null && minecraft.player != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1f + minecraft.player.getRandom().nextFloat() * 0.1f, 0.2f));
        }
    }
}
