package horizonslegacy.vat.client;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.recipe.CreatureTrait;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.vat.CreatureInfusions;
import horizonslegacy.vat.SelfInfusions;
import horizonslegacy.vat.VatBlockEntity;
import horizonslegacy.vat.VatMenu;
import horizonslegacy.vat.VatMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/** The vat's screen: the hearts and the infusions of who is in it, and the two places for growing (Thaumic Horizons' GuiVat). */
final class VatScreen extends PictureScreen<VatMenu> {
    private static final int HEARTS_A_ROW = 9;
    /** Two rows of hearts fit the panel over the slots. */
    private static final int MOST_HEARTS = 2 * HEARTS_A_ROW;
    private static final int PANEL_MIDDLE = 87;
    private static final int CREATURE_ICONS = 209;
    private static final int SELF_ICONS = 225;

    /** An infusion's picture and name. */
    private record Mark(int u, int v, Component name) {
    }

    VatScreen(VatMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, HorizonsLegacy.id("textures/gui/guivat.png"), 176, 209);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        if (!menu.skilled()) {
            graphics.blit(picture, leftPos + 58, topPos + 30, 176, 163, 57, 20);
        }
        VatBlockEntity vat = menu.vat();
        if (vat == null) {
            return;
        }
        LivingEntity subject = vat.subject();
        if (subject != null) {
            hearts(graphics, subject.getHealth(), subject.getMaxHealth());
        } else if (hasBody(vat)) {
            hearts(graphics, vat.bodyHealth(), VatBlockEntity.BODY_HEALTH);
        }
        List<Mark> marks = marks(vat, subject);
        for (int i = 0; i < marks.size(); i++) {
            graphics.blit(picture, leftPos + markX(i), topPos + markY(i), marks.get(i).u(), marks.get(i).v(), 16, 16);
        }
    }

    private static boolean hasBody(VatBlockEntity vat) {
        return vat.mode() == VatMode.BODY || vat.mode() == VatMode.INFUSING;
    }

    /** A heart for every two points; of a creature with more than the panel holds, one row that stands for the whole of it and the numbers below. */
    private void hearts(GuiGraphics graphics, float health, float most) {
        int half = Mth.ceil(health);
        int hearts = Mth.ceil(most / 2);
        if (hearts > MOST_HEARTS) {
            hearts = HEARTS_A_ROW;
            half = Mth.ceil(health / most * 2 * HEARTS_A_ROW);
            String numbers = Mth.ceil(health) + "/" + Mth.ceil(most);
            graphics.drawString(font, numbers, leftPos + PANEL_MIDDLE - font.width(numbers) / 2, topPos + 18, 0xE8E0E0);
        }
        for (int i = 0; i < hearts; i++) {
            int x = leftPos + 56 + 7 * (i % HEARTS_A_ROW);
            int y = topPos + 12 + 7 * (i / HEARTS_A_ROW);
            graphics.blit(picture, x, y, 176, 120, 7, 6);
            if (half > 2 * i) {
                graphics.blit(picture, x, y, 176, 126, half == 2 * i + 1 ? 4 : 7, 6);
            }
        }
    }

    private static List<Mark> marks(VatBlockEntity vat, @Nullable LivingEntity subject) {
        List<Mark> marks = new ArrayList<>();
        if (subject instanceof Player player) {
            SelfInfusions infusions = SelfInfusions.of(player);
            add(marks, infusions == null ? Set.of() : infusions.traits());
        } else if (subject != null) {
            CreatureInfusions infusions = CreatureInfusions.of(subject);
            for (CreatureTrait trait : infusions == null ? Set.<CreatureTrait>of() : infusions.traits()) {
                marks.add(new Mark(16 * trait.ordinal(), CREATURE_ICONS, trait.displayName()));
            }
        } else if (hasBody(vat)) {
            add(marks, vat.bodyTraits());
        }
        return marks;
    }

    private static void add(List<Mark> marks, Set<SelfTrait> traits) {
        for (SelfTrait trait : traits) {
            marks.add(new Mark(16 * trait.ordinal(), SELF_ICONS, trait.displayName()));
        }
    }

    private static int markX(int index) {
        return 55 + 16 * (index % 4);
    }

    private static int markY(int index) {
        return 56 + 17 * (index / 4);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (menu.vat() == null || !menu.getCarried().isEmpty()) {
            return;
        }
        List<Mark> marks = marks(menu.vat(), menu.vat().subject());
        for (int i = 0; i < marks.size(); i++) {
            if (isOver(markX(i), markY(i), 16, 16, mouseX, mouseY)) {
                graphics.renderTooltip(font, marks.get(i).name(), mouseX, mouseY);
            }
        }
    }
}
