package horizonslegacy.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.HorizonsLegacy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;

/** Creatures standing in a page, drawn alive as the inventory draws the player. */
final class Sketch {
    /** Pixels to a block at most, so that a chicken stays smaller than a cow. */
    private static final int LARGEST = 24;
    /** How much longer than its hitbox is wide a creature looks from the side. */
    private static final float LENGTH = 1.7f;
    private static final float TURN = 38;
    private static final float TILT = (float) Math.toRadians(-12);

    private static final Map<EntityType<?>, LivingEntity> MADE = new HashMap<>();
    /** Creatures that cannot be made or drawn outside a world. */
    private static final Set<EntityType<?>> UNABLE = new HashSet<>();
    @Nullable
    private static Level madeIn;

    private Sketch() {
    }

    /** Lets the creatures go, and the world they were made in. */
    static void forget() {
        MADE.clear();
        madeIn = null;
    }

    /** A creature of this kind that lives in pages only, or null when there can be none. */
    @Nullable
    static LivingEntity creature(EntityType<?> type) {
        Level level = Minecraft.getInstance().level;
        if (level == null || UNABLE.contains(type)) {
            return null;
        }
        if (level != madeIn) {
            forget();
            madeIn = level;
        }
        LivingEntity made = MADE.get(type);
        if (made == null) {
            try {
                made = type.create(level) instanceof LivingEntity living ? living : null;
            } catch (RuntimeException e) {
                unable(type, e);
            }
            if (made == null) {
                UNABLE.add(type);
                return null;
            }
            MADE.put(type, made);
        }
        return made;
    }

    /** Draws a creature of this kind on the floor of the box; false when it cannot be. */
    static boolean draw(GuiGraphics graphics, EntityType<?> type, int x, int y, int width, int height) {
        LivingEntity creature = creature(type);
        return creature != null && draw(graphics, creature, x, y, width, height);
    }

    static boolean draw(GuiGraphics graphics, LivingEntity creature, int x, int y, int width, int height) {
        if (UNABLE.contains(creature.getType())) {
            return false;
        }
        int scale = Mth.floor(Math.min(LARGEST, Math.min(height / creature.getBbHeight(), width / (creature.getBbWidth() * LENGTH))));
        if (Minecraft.getInstance().player != null && creature != Minecraft.getInstance().player) {
            creature.tickCount = Minecraft.getInstance().player.tickCount;
        }
        float body = creature.yBodyRot;
        float bodyBefore = creature.yBodyRotO;
        float yaw = creature.getYRot();
        float pitch = creature.getXRot();
        float pitchBefore = creature.xRotO;
        float head = creature.yHeadRot;
        float headBefore = creature.yHeadRotO;
        creature.yBodyRot = creature.yBodyRotO = 180 + TURN;
        creature.setYRot(180 + TURN);
        creature.setXRot(0);
        creature.xRotO = 0;
        creature.yHeadRot = creature.yHeadRotO = 180 + TURN / 2;
        PoseStack.Pose before = graphics.pose().last();
        try {
            Quaternionf camera = new Quaternionf().rotateX(TILT);
            InventoryScreen.renderEntityInInventory(graphics, x + width / 2, y + height, Math.max(1, scale),
                    new Quaternionf().rotateZ(Mth.PI).mul(camera), camera, creature);
            return true;
        } catch (RuntimeException e) {
            // another mod's creature may need a world around it
            while (graphics.pose().last() != before) {
                graphics.pose().popPose();
            }
            unable(creature.getType(), e);
            return false;
        } finally {
            creature.yBodyRot = body;
            creature.yBodyRotO = bodyBefore;
            creature.setYRot(yaw);
            creature.setXRot(pitch);
            creature.xRotO = pitchBefore;
            creature.yHeadRot = head;
            creature.yHeadRotO = headBefore;
        }
    }

    private static void unable(EntityType<?> type, RuntimeException e) {
        UNABLE.add(type);
        HorizonsLegacy.LOGGER.warn("No picture of {} in recipe pages: {}", EntityType.getKey(type), e.toString());
    }
}
