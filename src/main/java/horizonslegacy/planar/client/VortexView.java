package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.planar.PlanarContent;
import horizonslegacy.planar.PlanarVortexBlockEntity;
import horizonslegacy.planar.plane.PocketPlanes;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;

/** What a player sees, hears and feels of a planar vortex (Thaumic Horizons' TileVortexRender). */
final class VortexView {
    private static final Map<PlanarVortexBlockEntity, VortexView> SEEN = new IdentityHashMap<>();
    private static final ResourceLocation SWIRL = new ResourceLocation("thaumiclegacy", "textures/misc/vortex.png");
    private static final double SIGHT = 64;
    /** Half the width of the aura of a vortex nobody holds, and of its middle once it is at peace. */
    private static final float AURA = 4;
    private static final float HEART = 3;
    private static final float CORE = 0.8f;
    /** How much smaller six beams press the aura. */
    private static final float PRESSED = 1 / 3f;
    private static final int AURA_ROW = 0;
    private static final int HEART_ROW = 2;
    /** Ticks a turn of the first aspect's aura takes, and how many more each following one's. */
    private static final int TURN = 500;
    private static final int TURN_MORE = 50;
    /** The colour of the aura on the far side of every vortex: the water between the worlds. */
    private static final int BETWEEN = 0x3CD4FC;
    /** How bright the flames are round a middle at peace. */
    private static final int FLAMES = 0xBFBFBF;
    /** The whirl that shows by day, its two layers' sizes with the aura at its full, how many ticks a turn takes them, and the glow in it. */
    private static final float WHIRL = 2.4f;
    private static final float WHIRL_WITHIN = 1.7f;
    private static final int WHIRL_TURN = 240;
    private static final int WHIRL_TURN_WITHIN = 150;
    private static final float GLOW = 1.25f;
    private static final int GLOWING = 0xB070FF;
    /** The glows on their sheet, across and down. */
    private static final int GLOWS = 4;
    /** From how near its aura thins out before the eye, and how much of it is left to who stands in its place, eyes a block above it. */
    private static final double THINS = 2.5;
    private static final double THIN = 1.3;
    private static final float LEFT = 0.08f;
    /** How far under a vortex a floor may cut its aura. */
    private static final int FLOOR_NEAR = 5;
    private static final float OVER_FLOOR = 0.03f;
    /**
     * The picture of the whirl from its middle outwards: up to this part of its half width it is all but solid, over the next it thins
     * out. And the part of the flames' picture that is solid.
     */
    private static final float SOLID = 0.46f;
    private static final float SOLID_THERE = 0.92f;
    private static final float THINNING = 2.1f;
    private static final float DARK = 0.3f;
    /** Looks for see-through blocks before a vortex: so many lines of sight each way over its aura, every so many ticks. */
    private static final int LINES = 7;
    private static final int LOOKS = 2;

    private final PlanarVortexBlockEntity vortex;
    private float size;
    private float sizeBefore;
    private float swirl;
    private float swirlBefore;
    /** The height of the floor under it; far below when there is none. */
    private double floor;
    /** Whether something see-through lies before it. */
    private boolean veiled;
    private Hum hum;

    private VortexView(PlanarVortexBlockEntity vortex) {
        this.vortex = vortex;
        size = pressed() ? PRESSED : 1;
        sizeBefore = size;
        floor = findFloor();
        hum = new Hum(vortex);
        Minecraft.getInstance().getSoundManager().play(hum);
    }

    // ---- every tick ----

    /** Called for every vortex this client knows, each tick. */
    static void tick(PlanarVortexBlockEntity vortex) {
        SEEN.computeIfAbsent(vortex, VortexView::new).tick();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && vortex.count() >= PlanarVortexBlockEntity.OPENING && !vortex.collapsing() && !vortex.stable()) {
            vortex.pull(player);
        }
    }

    static void forget() {
        SEEN.clear();
    }

    private boolean pressed() {
        return vortex.beams() >= PlanarVortexBlockEntity.BEAMS && vortex.count() >= PlanarVortexBlockEntity.OPENING;
    }

    private void tick() {
        sizeBefore = size;
        size += ((pressed() ? PRESSED : 1) - size) * 0.15f;
        swirlBefore = swirl;
        int last = TURN + TURN_MORE * Math.max(0, vortex.aspects().size() - 1);
        swirl += 360f / last * 20 * core(0) / (1 + 2 * vortex.beams());
        if (swirl >= 360) {
            swirl -= 360;
            swirlBefore -= 360;
        }
        if (vortex.getLevel().getGameTime() % 10 == 0) {
            floor = findFloor();
        }
        if (vortex.getLevel().getGameTime() % LOOKS == 0) {
            veiled = findVeil(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        }
        if (vortex.getLevel().getGameTime() % 40 == 0 && !Minecraft.getInstance().getSoundManager().isActive(hum)) {
            hum = new Hum(vortex); // the sounds have been loaded anew
            Minecraft.getInstance().getSoundManager().play(hum);
        }
    }

    /** The top of the first thing under it that would cut its aura. */
    private double findFloor() {
        Level level = vortex.getLevel();
        for (int down = 1; down <= FLOOR_NEAR; down++) {
            BlockPos pos = vortex.getBlockPos().below(down);
            BlockState state = level.getBlockState(pos);
            double top = Math.max(state.getCollisionShape(level, pos).max(Direction.Axis.Y), state.getFluidState().getHeight(level, pos));
            if (top > 0) { // an empty shape's top lies below everything
                return pos.getY() + top;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    /** Whether water, ice, glass or the like lies between the eye and any part of its aura. */
    private boolean findVeil(Vec3 eye) {
        Vec3 way = Vec3.atCenterOf(vortex.getBlockPos()).subtract(eye);
        double distance = way.length();
        if (distance > SIGHT || distance < 1) {
            return false;
        }
        Vec3 across = way.cross(Math.abs(way.y) > 0.9 * distance ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 along = way.cross(across).normalize();
        double apart = 2 * AURA * size / LINES;
        for (int row = 0; row < LINES; row++) {
            for (int column = 0; column < LINES; column++) {
                Vec3 end = eye.add(way).add(across.scale((column - LINES / 2) * apart)).add(along.scale((row - LINES / 2) * apart));
                if (veiled(eye, end)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether a line of sight meets something see-through before anything solid. */
    private boolean veiled(Vec3 eye, Vec3 end) {
        Level level = vortex.getLevel();
        return BlockGetter.traverseBlocks(eye, end, level, (around, pos) -> {
            BlockState state = around.getBlockState(pos);
            if (state.isAir() || pos.equals(vortex.getBlockPos())) {
                return null;
            }
            return seeThrough(state) ? Boolean.TRUE : state.isSolidRender(around, pos) ? Boolean.FALSE : null;
        }, around -> false);
    }

    private static boolean seeThrough(BlockState state) {
        if (!state.getFluidState().isEmpty() && ItemBlockRenderTypes.getRenderLayer(state.getFluidState()) == RenderType.translucent()) {
            return true;
        }
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getRenderTypes(state, RandomSource.create(0), ModelData.EMPTY)
                .contains(RenderType.translucent());
    }

    /** How far its middle has opened, 0 to 1. */
    private float core(float partial) {
        if (vortex.collapsing()) {
            return Mth.clamp(1 - (vortex.count() + partial) / PlanarVortexBlockEntity.COLLAPSE, 0, 1);
        }
        return Mth.clamp((vortex.count() + partial) / PlanarVortexBlockEntity.OPENING, 0, 1);
    }

    // ---- its looks ----

    static void draw(RenderLevelStageEvent event) {
        boolean early = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!early && event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || SEEN.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        SEEN.keySet().removeIf(vortex -> vortex.isRemoved() || vortex.getLevel() != minecraft.level);
        Vec3 eye = event.getCamera().getPosition();
        List<VortexView> shown = new ArrayList<>(SEEN.size());
        for (VortexView view : SEEN.values()) {
            if (early == view.early(eye) && view.distance(eye) < SIGHT && event.getFrustum().isVisible(new AABB(view.vortex.getBlockPos()).inflate(AURA))) {
                shown.add(view);
            }
        }
        if (shown.isEmpty()) {
            return;
        }
        shown.sort((one, other) -> Double.compare(other.distance(eye), one.distance(eye)));
        ThaumicLegacyApi.clientLook().drawEffects(event, (pose, buffers) -> shown.forEach(view -> view.draw(pose, buffers, eye, event.getPartialTick())));
    }

    /**
     * Whether water, ice and glass are drawn over it. Those behind it would lie over its thin parts too: only when some lie before it. The ice and the water that a plane's vortex stands on lie behind it. A shader pack draws it last in any case.
     */
    private boolean early(Vec3 eye) {
        if (PocketPlanes.isPocketPlane(vortex.getLevel())) {
            return eye.y < vortex.getBlockPos().getY();
        }
        return veiled || ThaumicLegacyApi.clientLook().shaderPackInUse();
    }

    /** Whether the vortex there is drawn after the see-through blocks, and with it what lies over it. */
    static boolean late(Level level, @Nullable BlockPos pos, Vec3 eye) {
        VortexView view = pos != null && level.getBlockEntity(pos) instanceof PlanarVortexBlockEntity vortex ? SEEN.get(vortex) : null;
        return view != null && !view.early(eye);
    }

    /**
     * One drawn before the water, ice and glass has written no depth: those behind it would lie over it as well as those before it. So the
     * part of it that nothing shows through hides them.
     */
    static void hide(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || SEEN.isEmpty() || ThaumicLegacyApi.clientLook().shaderPackInUse()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        List<VortexView> hiding = SEEN.values().stream().filter(view -> view.early(eye) && view.distance(eye) < SIGHT).toList();
        if (hiding.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick();
        ThaumicLegacyApi.clientLook().drawEffects(event, (pose, buffers) -> hiding.forEach(view -> {
            float radius = view.solid(eye, partial);
            if (radius > 0) {
                pose.pushPose();
                view.face(pose, eye);
                Billboard.hiding(pose, buffers, radius);
                pose.popPose();
            }
        }));
    }

    /** How far from its middle more than half of what is behind it is covered. */
    private float solid(Vec3 eye, float partial) {
        float alpha = alpha(eye);
        boolean calm = vortex.steady() || pressed();
        float radius = calm ? alpha > 0.5f ? DARK * HEART : 0 : CORE * core(partial) * covering(0.8f * thin(eye));
        if (!PocketPlanes.isPocketPlane(vortex.getLevel())) {
            radius = Math.max(radius, WHIRL * half(partial) / AURA * covering(0.95f * alpha * day(partial)));
        }
        return radius;
    }

    /** The part of the whirl's half width within which it covers more than half, drawn with this alpha. */
    private static float covering(float alpha) {
        float least = 0.5f / Math.max(alpha, 0.01f);
        return least >= 1 ? 0 : least > SOLID_THERE ? SOLID * (1 - least) / (1 - SOLID_THERE) : SOLID + (SOLID_THERE - least) / THINNING;
    }

    private double distance(Vec3 eye) {
        return eye.distanceTo(Vec3.atCenterOf(vortex.getBlockPos()));
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float partial) {
        boolean within = PocketPlanes.isPocketPlane(vortex.getLevel());
        float thin = thin(eye);
        float alpha = alpha(eye);
        Draped to = new Draped(pose, buffers, floor + OVER_FLOOR - eye.y);
        pose.pushPose();
        face(pose, eye);
        List<Aspect> aspects = vortex.aspects().aspects();
        int frame = Billboard.frame(Billboard.NODE_FRAMES, vortex.getBlockPos().getX());
        float open = core(partial);
        float half = half(partial);
        boolean calm = vortex.steady() || pressed();
        if (within) {
            to.node(true, AURA_ROW, frame, half, angle(0, partial), BETWEEN, alpha);
        } else {
            float day = day(partial);
            aura(to, aspects, frame, half, alpha, 1 - 0.65f * day, partial, false);
            if (day > 0) {
                whirl(to, half / AURA, alpha * day, partial, !calm);
            }
        }
        if (calm) {
            float turned = angle(aspects.size() - 1, partial);
            to.node(false, HEART_ROW, frame, HEART, turned, FLAMES, alpha);
            // smaller and turned another way, it lets the flames lick over the edge of the dark
            to.node(false, HEART_ROW, frame + Billboard.NODE_FRAMES / 2, HEART * 0.8f, 115 - turned, FLAMES, alpha * 0.9f);
        } else {
            swirl(to, CORE * open, Mth.lerp(partial, swirlBefore, swirl), 0.8f * thin);
        }
        if (vortex.plane() >= 0) {
            aura(to, aspects, frame, 0.5f, alpha, 1, partial, true);
        }
        pose.popPose();
    }

    /** Moves the pose from the eye to its middle and turns it to the camera. */
    private void face(PoseStack pose, Vec3 eye) {
        Vec3 way = Vec3.atCenterOf(vortex.getBlockPos()).subtract(eye);
        double distance = way.length();
        // the hills of a plane are close round its vortex: drawn a little nearer and as much smaller, the aura looks the same and is whole
        float nearer = PocketPlanes.isPocketPlane(vortex.getLevel()) && distance > 0 ? (float) (1 - Math.min(0.35, 1.6 / distance)) : 1;
        pose.translate(way.x * nearer, way.y * nearer, way.z * nearer);
        pose.scale(nearer, nearer, nearer);
        Billboard.face(pose);
    }

    /** How much of it is left before the eye: on the way through, a picture this large would be one flat colour over everything. */
    private float thin(Vec3 eye) {
        return (float) Mth.clampedMap(distance(eye), THIN, THINS, LEFT, 1);
    }

    private float alpha(Vec3 eye) {
        return (float) ((SIGHT - distance(eye)) / SIGHT) * thin(eye);
    }

    /** Half the width of its aura. */
    private float half(float partial) {
        return AURA * Mth.lerp(partial, sizeBefore, size) * (vortex.collapsing() ? 0.4f + 0.6f * core(partial) : 1);
    }

    /** How bright the sky behind it is, 0 to 1. */
    private float day(float partial) {
        if (!(vortex.getLevel() instanceof ClientLevel level)) {
            return 0;
        }
        return Mth.clamp((level.getSkyDarken(partial) - 0.2f) / 0.8f, 0, 1) * level.getBrightness(LightLayer.SKY, vortex.getBlockPos()) / 15;
    }

    /** The aspects' layers, the dark ones last: they temper the light of the others, which would be plain white. */
    private void aura(Draped to, List<Aspect> aspects, int frame, float half, float alpha, float temper, float partial, boolean solid) {
        float each = alpha / Math.max(1, aspects.size() / 2f);
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < aspects.size(); i++) {
                Aspect aspect = aspects.get(i);
                if (aspect.additive() == (pass == 0)) {
                    to.node(aspect.additive() && !solid, AURA_ROW, frame, half, angle(i, partial), aspect.colour(), aspect.additive() ? each : each * 1.5f * temper);
                }
            }
        }
    }

    /**
     * Light added to a bright sky is only white, and the aura one flat disc: by day the whirl of the vortex shows in it, from violet at
     * its rim to black, with a ring of light where it falls into the middle.
     */
    private void whirl(Draped to, float scale, float alpha, float partial, boolean glowing) {
        long time = vortex.getLevel().getGameTime();
        swirl(to, WHIRL * scale, (time % WHIRL_TURN + partial) * 360 / WHIRL_TURN, 0.95f * alpha);
        swirl(to, WHIRL_WITHIN * scale, (time % WHIRL_TURN_WITHIN + partial) * 360 / WHIRL_TURN_WITHIN, 0.6f * alpha);
        if (glowing) {
            to.picture(LegacyTextures.WISP, true, GLOW * scale, 0, 0, 0, 1f / GLOWS, 1f / GLOWS, GLOWING, alpha);
        }
    }

    private static void swirl(Draped to, float half, float degrees, float alpha) {
        to.picture(SWIRL, false, half, degrees, 0, 0, 1, 1, 0xFFFFFF, alpha);
    }

    private float angle(int layer, float partial) {
        int turn = TURN + TURN_MORE * Math.max(0, layer);
        return (vortex.getLevel().getGameTime() % turn + partial) * 360 / turn;
    }

    // ---- its sound ----

    /** The hum of one vortex, louder the nearer it is; it ends with the vortex. */
    private static final class Hum extends AbstractTickableSoundInstance {
        private final PlanarVortexBlockEntity vortex;

        private Hum(PlanarVortexBlockEntity vortex) {
            super(PlanarContent.VORTEX_SOUND.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.vortex = vortex;
            looping = true;
            attenuation = Attenuation.NONE; // its own rule below reaches farther than the game's
            x = vortex.getBlockPos().getX() + 0.5;
            y = vortex.getBlockPos().getY() + 0.5;
            z = vortex.getBlockPos().getZ() + 0.5;
            volume = loudness();
        }

        private float loudness() {
            LocalPlayer player = Minecraft.getInstance().player;
            return player == null ? 0 : (float) (1 / (1 + Math.sqrt(player.distanceToSqr(x, y, z)) / 8));
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (vortex.isRemoved() || vortex.getLevel() != Minecraft.getInstance().level) {
                stop();
            } else {
                volume = loudness();
            }
        }
    }
}
