package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import horizonslegacy.planar.VortexAttenuatorBlockEntity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * An attenuator's beam and the rings that run over whatever it meets (Thaumic Horizons' FXSonic). They are drawn when every block
 * entity and vortex has been, for they lie over the vortex they hold.
 */
final class VortexAttenuatorRenderer implements BlockEntityRenderer<VortexAttenuatorBlockEntity> {
    /** Those that the camera sees in this frame. */
    private static final Set<VortexAttenuatorBlockEntity> SEEN = new LinkedHashSet<>();
    private static final int CERULEAN = 0x0080FF;
    private static final int BEAM_ALPHA = 102;
    private static final int RIBBONS = 3;
    /** Half the width of a ribbon where it leaves the machine. */
    private static final float NOZZLE = 0.15f;
    /** Ticks after which the beam's turning and running begin anew without a jump. */
    private static final int BEAM_ROUND = 360;
    /** The flare at the beam's end: half its width, and its sixteen cells on the effects' sheet. */
    private static final float FLARE = 0.2f;
    private static final int FLARE_CELL = 80;
    private static final int SHEET = 16;
    private static final int COLOUR = 0x008080;
    private static final int FRAMES = 15;
    private static final ResourceLocation[] RIPPLES = new ResourceLocation[FRAMES];
    /** How long each of the three rings lives, in ticks; begun together, they soon run apart. */
    private static final int[] LIVES = {11, 12, 13};
    /** The half shell they are drawn on, of radius 1: rings of points from its pole to its rim. */
    private static final int RINGS = 6;
    private static final int STEPS = 20;
    private static final float[] SIN = new float[STEPS + 1];
    private static final float[] COS = new float[STEPS + 1];

    static {
        for (int i = 0; i < FRAMES; i++) {
            RIPPLES[i] = new ResourceLocation("thaumiclegacy", "textures/models/ripple" + (i + 1) + ".png");
        }
        for (int i = 0; i <= STEPS; i++) {
            SIN[i] = Mth.sin(Mth.TWO_PI * i / STEPS);
            COS[i] = Mth.cos(Mth.TWO_PI * i / STEPS);
        }
    }

    @Override
    public void render(VortexAttenuatorBlockEntity attenuator, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (attenuator.powered()) {
            SEEN.add(attenuator);
        }
    }

    static void draw(RenderLevelStageEvent event) {
        boolean early = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!early && event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || SEEN.isEmpty()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        List<VortexAttenuatorBlockEntity> shown = new ArrayList<>(SEEN);
        if (early) { // those of a vortex that is drawn later wait for it
            shown.removeIf(attenuator -> VortexView.late(attenuator.getLevel(), attenuator.target(), eye));
        }
        SEEN.removeAll(shown);
        if (shown.isEmpty()) {
            return;
        }
        ThaumicLegacyApi.clientLook().drawEffects(event, (pose, buffers) -> shown.forEach(attenuator -> {
            Vec3 at = Vec3.atCenterOf(attenuator.getBlockPos()).subtract(eye);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            draw(attenuator, event.getPartialTick(), pose, buffers);
            pose.popPose();
        }));
    }

    /** The pose's origin is the middle of the machine. */
    private static void draw(VortexAttenuatorBlockEntity attenuator, float partial, PoseStack pose, MultiBufferSource buffers) {
        Level level = attenuator.getLevel();
        Direction facing = attenuator.facing();
        BlockPos met = attenuator.getBlockPos().relative(facing, attenuator.end());
        long time = level.getGameTime() + (met.asLong() & 63);
        pose.mulPose(facing.getRotation());
        int length = attenuator.end() - 1;
        if (length > 0) {
            beam(pose, buffers, length, time % BEAM_ROUND + partial);
            pose.pushPose();
            pose.translate(0, length, 0);
            pose.mulPose(facing.getRotation().conjugate());
            Billboard.face(pose);
            int cell = FLARE_CELL + (int) (time % SHEET);
            float left = cell % SHEET / (float) SHEET;
            float top = cell / SHEET / (float) SHEET;
            VertexConsumer flare = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(LegacyTextures.PARTICLES, true));
            Billboard.square(pose, flare, FLARE, 0, left, top, left + 1f / SHEET, top + 1f / SHEET, CERULEAN, 0.5f);
            pose.popPose();
        }
        if (attenuator.target() == null && level.isEmptyBlock(met)) {
            return;
        }
        pose.translate(0, attenuator.end(), 0);
        pose.mulPose(Axis.XP.rotationDegrees(180)); // the rings bulge towards the machine
        for (int life : LIVES) {
            int frame = Math.min(FRAMES, (int) ((FRAMES - 1) * (time % life + partial) / life) + 1);
            shell(pose.last().pose(), buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(RIPPLES[frame - 1], true)));
        }
    }

    /** Three ribbons round one line, turning, twice as wide at their end as at the nozzle; their picture runs along them. */
    private static void beam(PoseStack pose, MultiBufferSource buffers, float length, float time) {
        VertexConsumer to = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(LegacyTextures.BEAM1, true));
        for (int ribbon = 0; ribbon < RIBBONS; ribbon++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(time * 5 + 180f * ribbon / RIBBONS));
            Matrix4f matrix = pose.last().pose();
            float along = (float) ribbon / RIBBONS - time * 0.2f;
            Billboard.corner(matrix, to, -NOZZLE, 0, 0, 0, along, CERULEAN, BEAM_ALPHA, LightTexture.FULL_BRIGHT);
            Billboard.corner(matrix, to, -NOZZLE * 2, length, 0, 0, along + length, CERULEAN, BEAM_ALPHA, LightTexture.FULL_BRIGHT);
            Billboard.corner(matrix, to, NOZZLE * 2, length, 0, 1, along + length, CERULEAN, BEAM_ALPHA, LightTexture.FULL_BRIGHT);
            Billboard.corner(matrix, to, NOZZLE, 0, 0, 1, along, CERULEAN, BEAM_ALPHA, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    private static void shell(Matrix4f matrix, VertexConsumer to) {
        for (int ring = 0; ring < RINGS; ring++) {
            float near = Mth.HALF_PI * ring / RINGS;
            float far = Mth.HALF_PI * (ring + 1) / RINGS;
            for (int step = 0; step < STEPS; step++) {
                point(matrix, to, near, step);
                point(matrix, to, near, step + 1);
                point(matrix, to, far, step + 1);
                point(matrix, to, far, step);
            }
        }
    }

    private static void point(Matrix4f matrix, VertexConsumer to, float down, int step) {
        float out = Mth.sin(down);
        float x = out * COS[step];
        float z = out * SIN[step];
        Billboard.corner(matrix, to, x, Mth.cos(down), z, x / 2 + 0.5f, z / 2 + 0.5f, COLOUR, 255, LightTexture.FULL_BRIGHT);
    }

    /** The rings lie up to ten blocks from the machine. */
    @Override
    public boolean shouldRenderOffScreen(VortexAttenuatorBlockEntity attenuator) {
        return true;
    }
}
