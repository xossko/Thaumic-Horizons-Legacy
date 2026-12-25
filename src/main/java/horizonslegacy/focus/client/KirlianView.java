package horizonslegacy.focus.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.focus.lens.Lens;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * The lens of air: every creature within 24 blocks shows through walls, the living as spreading ripples, the undead as two vortices
 * turning against each other. Drawn over the finished picture, at the places the world's own matrices give, so that it is the same with
 * every renderer and shader pack.
 */
final class KirlianView {
    private static final ResourceLocation RIPPLE = HorizonsLegacy.id("textures/fx/ripple.png");
    private static final ResourceLocation VORTEX = HorizonsLegacy.id("textures/fx/vortex.png");
    private static final double REACH = 24;
    private static final int PERIOD = 16;
    /** Steps of strength from nothing to solid. */
    private static final int STRENGTHS = 100;
    /** What the projection gives for the field of view of 70 degrees the sizes were made for. */
    private static final float USUAL_ZOOM = 1.428f;
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;

    private KirlianView() {
    }

    /** One picture on the screen: its middle, half its side, its turn and how strong it is. */
    private record Mark(float x, float y, float size, float turn, float alpha) {
        private int strength() {
            return Math.round(alpha * STRENGTHS);
        }

        private void draw(BufferBuilder buffer, Matrix4f pose) {
            for (int corner = 0; corner < 4; corner++) {
                float angle = (turn + 45 + 90 * corner) * Mth.DEG_TO_RAD;
                float reach = size * Mth.SQRT_OF_TWO;
                buffer.vertex(pose, x + Mth.cos(angle) * reach, y - Mth.sin(angle) * reach, 0)
                        .uv(corner == 0 || corner == 3 ? 1 : 0, corner < 2 ? 0 : 1).endVertex();
            }
        }
    }

    /**
     * Keeps the matrices the world was drawn with, for the picture drawn over it in the same frame. Not at AFTER_LEVEL: there Forge
     * hands over the pose of the projection instead of the view.
     */
    static void world(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && LensView.worn() == Lens.KIRLIAN) {
            VIEW.set(event.getPoseStack().last().pose());
            PROJECTION.set(event.getProjectionMatrix());
            camera = event.getCamera().getPosition();
        }
    }

    static void draw(ForgeGui gui, GuiGraphics graphics, float partial, int width, int height) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || LensView.worn() != Lens.KIRLIAN || !game.options.getCameraType().isFirstPerson()) {
            return;
        }
        List<Mark> living = new ArrayList<>();
        List<Mark> undead = new ArrayList<>();
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(REACH), e -> e instanceof LivingEntity && !(e instanceof ArmorStand) && !e.isSpectator())) {
            mark((LivingEntity) entity, player, partial, width, height, living, undead);
        }
        draw(graphics, RIPPLE, living);
        draw(graphics, VORTEX, undead);
    }

    private static void mark(LivingEntity creature, LocalPlayer player, float partial, int width, int height, List<Mark> living, List<Mark> undead) {
        Vec3 middle = creature.getPosition(partial).add(0, creature.getBbHeight() / 2, 0);
        Vec3 way = middle.subtract(camera);
        float distance = (float) Math.max(0.5, middle.distanceTo(player.getEyePosition(partial)));
        Vector4f at = new Vector4f((float) way.x, (float) way.y, (float) way.z, 1).mul(VIEW).mul(PROJECTION);
        if (at.w <= 0.05f) {
            return;
        }
        float x = width * (1 + at.x / at.w) / 2;
        float y = height * (1 - at.y / at.w) / 2;
        float size = Math.min(creature.getBbWidth(), creature.getBbHeight()) * Math.min(width, height) / distance * PROJECTION.m11() / USUAL_ZOOM;
        float age = creature.tickCount + partial;
        if (creature.getMobType() == MobType.UNDEAD) {
            float alpha = 0.25f - distance / 140;
            undead.add(new Mark(x, y, size * 2, age, alpha));
            undead.add(new Mark(x, y, size, -age, alpha));
            return;
        }
        int ripples = Math.min(4, (int) (48 / distance + 1));
        for (int i = 0; i < ripples; i++) {
            float phase = (i * (float) PERIOD / ripples + age) % PERIOD;
            // it thins out as it gets widest, where it would otherwise vanish at once
            living.add(new Mark(x, y, size * phase / 12, 0, (0.38f - distance / 80) * Math.min(1, (PERIOD - phase) / 4)));
        }
    }

    private static void draw(GuiGraphics graphics, ResourceLocation picture, List<Mark> marks) {
        if (marks.isEmpty()) {
            return;
        }
        RenderSystem.setShaderTexture(0, picture);
        // the shaders that take a colour with each corner throw away what is fainter than a tenth
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        Matrix4f pose = graphics.pose().last().pose();
        marks.sort(Comparator.comparingInt(Mark::strength));
        for (int first = 0, next; first < marks.size(); first = next) {
            int strength = marks.get(first).strength();
            // a herd has many marks and few strengths: those of one go in one draw
            for (next = first + 1; next < marks.size() && marks.get(next).strength() == strength; next++) {
            }
            if (strength > 0) {
                RenderSystem.setShaderColor(1, 1, 1, strength / (float) STRENGTHS);
                buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                marks.subList(first, next).forEach(mark -> mark.draw(buffer, pose));
                BufferUploader.drawWithShader(buffer.end());
            }
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
