package horizonslegacy.vat.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import horizonslegacy.vat.VatContent;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/** What one sees from inside a vat: its liquid is water to the eye. */
public final class VatView {
    private static final ResourceLocation RIPPLES = new ResourceLocation("textures/misc/underwater.png");
    /** The fog of 1.7.10's water, thicker by a tenth of what is left with every block, within a fog between two distances. */
    private static final float NEAR = -5;
    private static final float FAR = 20;
    /** How much brighter than their place the ripples are. */
    private static final float SHINE = 1.45f;
    private static final float ALPHA = 0.5f;
    /** Times the picture of the ripples lies along the screen, and the degrees one turns for it to move by itself once. */
    private static final float REPEATS = 1.25f;
    private static final float TURN = 64;
    /** Milliseconds the light that blinds those who wake takes to fade, and how much of it is left where flashes are switched off. */
    private static final float DAZZLE = 450;
    private static final float DIM = 0.25f;

    private static long woken = Long.MIN_VALUE / 2;

    private VatView() {
    }

    /** Whether the eye is in a vat's liquid: a block of its own, which the game does not take for water by itself. */
    public static boolean inLiquid(Camera camera) {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getBlockState(camera.getBlockPosition()).is(VatContent.VAT_INTERIOR.get());
    }

    static void fogColour(ViewportEvent.ComputeFogColor event) {
        if (inLiquid(event.getCamera())) {
            event.setRed(0.02f);
            event.setGreen(0.02f);
            event.setBlue(0.2f);
        }
    }

    static void fog(ViewportEvent.RenderFog event) {
        if (inLiquid(event.getCamera())) {
            event.setNearPlaneDistance(NEAR);
            event.setFarPlaneDistance(FAR);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        }
    }

    /** One's eyes open in a new body: all is light for a moment. */
    static void wake() {
        woken = Util.getMillis();
    }

    static void overlay(RenderLevelStageEvent event) {
        Camera camera = event.getCamera();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || camera.isDetached()) {
            return;
        }
        if (inLiquid(camera)) {
            overScreen(() -> ripples(camera));
        }
        float left = 1 - (Util.getMillis() - woken) / DAZZLE;
        if (left > 0) {
            float most = Minecraft.getInstance().options.hideLightningFlash().get() ? DIM : 1;
            overScreen(() -> light(most * left * left));
        }
    }

    private static void ripples(Camera camera) {
        ClientLevel level = Minecraft.getInstance().level;
        float bright = Math.min(1, SHINE * LightTexture.getBrightness(level.dimensionType(), level.getMaxLocalRawBrightness(camera.getBlockPosition())));
        float u = -camera.getYRot() / TURN;
        float v = camera.getXRot() / TURN;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, RIPPLES);
        RenderSystem.setShaderColor(bright, bright, bright, ALPHA);
        BufferBuilder screen = Tesselator.getInstance().getBuilder();
        screen.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        screen.vertex(-1, -1, 0).uv(u + REPEATS, v + REPEATS).endVertex();
        screen.vertex(1, -1, 0).uv(u, v + REPEATS).endVertex();
        screen.vertex(1, 1, 0).uv(u, v).endVertex();
        screen.vertex(-1, 1, 0).uv(u + REPEATS, v).endVertex();
        BufferUploader.drawWithShader(screen.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static void light(float alpha) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder screen = Tesselator.getInstance().getBuilder();
        screen.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        screen.vertex(-1, -1, 0).color(0.88f, 0.92f, 1, alpha).endVertex();
        screen.vertex(1, -1, 0).color(0.88f, 0.92f, 1, alpha).endVertex();
        screen.vertex(1, 1, 0).color(0.88f, 0.92f, 1, alpha).endVertex();
        screen.vertex(-1, 1, 0).color(0.88f, 0.92f, 1, alpha).endVertex();
        BufferUploader.drawWithShader(screen.end());
    }

    /** Draws over the world and under the hand, from -1 to 1 each way. */
    private static void overScreen(Runnable drawing) {
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        drawing.run();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.restoreProjectionMatrix();
        view.popPose();
        RenderSystem.applyModelViewMatrix();
    }
}
