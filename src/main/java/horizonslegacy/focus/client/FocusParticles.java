package horizonslegacy.focus.client;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.focus.FocusEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.EffectParticle;

/** The area's own particles and the messages that call for them. */
public final class FocusParticles {
    /** Blocks from which an orb still shows. */
    private static final double FAR = 96;

    private static final ResourceLocation FRAY = HorizonsLegacy.id("textures/fx/fray.png");
    /** Half the width of the glow at a beam's end, for a beam of width 1 there. */
    private static final double GLOW = 0.25;
    private static final double LEAST_GLOW = 0.2;

    private FocusParticles() {
    }

    private static Camera camera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    /** Where this client looks from. */
    public static Vec3 eye() {
        return camera().getPosition();
    }

    /** A cross that flies off what comes apart. It covers what is behind it, so that it keeps its colour before a bright sky. */
    public static void fray(Level level, Vec3 at, Vec3 motion, int colour) {
        if (level instanceof ClientLevel shown) {
            RandomSource random = level.random;
            new EffectParticle(shown, at.x, at.y, at.z, FRAY, false).cells(4, 1, 0, 4, 3).colour(colour).life(12 + random.nextInt(7))
                    .size(0.09f + random.nextFloat() * 0.07f, 0.04f).alpha(1, 0, 3).motion(motion.x, motion.y, motion.z).drag(0.908f)
                    .turned(random.nextInt(31) - 15, 0).show();
        }
    }

    /** Where a beam ends and how wide it is there. */
    public record BeamEnd(Vec3 at, float width) {
    }

    /**
     * The end of a beam on a block. The glow there is a flat picture turned to the viewer, and would be cut off in a straight line where it
     * enters the wall or the ground: so it comes out along the beam as far as it dips, and is no wider than there is room for it.
     */
    public static BeamEnd onBlock(Player player, BlockHitResult hit, float width) {
        Vec3 end = hit.getLocation();
        Vec3 back = player.getEyePosition().subtract(end);
        double distance = back.length();
        double radius = width * GLOW;
        if (radius <= 0 || distance < 0.1) {
            return new BeamEnd(end, width);
        }
        back = back.scale(1 / distance);
        Camera camera = camera();
        Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        double facing = new Vec3(camera.getLookVector()).dot(out);
        double dips = Math.sqrt(Math.max(0, 1 - facing * facing));
        double rises = Math.max(0.05, back.dot(out));
        // through the eyes of the one who holds the beam its end seems to stay where it was; from beside it must not stop short of the block
        boolean own = camera.getEntity() == player && !camera.isDetached();
        double step = Math.min(radius * dips / rises, own ? distance * 0.4 : 0.5);
        if (dips > 0.001) {
            radius = Math.min(radius, step * rises / dips);
        }
        if (own) {
            radius *= 1 - step / distance;
        }
        Vec3 at = end.add(back.scale(step)).add(out.scale(0.02));
        Vec3 up = new Vec3(camera.getUpVector());
        Vec3 left = new Vec3(camera.getLeftVector());
        for (int i = 0; i < 8; i++) {
            float angle = i * Mth.PI / 4;
            Vec3 edge = at.add(up.scale(Mth.cos(angle) * radius)).add(left.scale(Mth.sin(angle) * radius));
            BlockHitResult met = player.level().clip(new ClipContext(at, edge, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (met.getType() != HitResult.Type.MISS) {
                radius = Math.min(radius, met.getLocation().distanceTo(at));
            }
        }
        return new BeamEnd(at, (float) (Math.max(LEAST_GLOW, radius) / GLOW));
    }

    public static void receive(FocusEffects.Shown shown) {
        if (Minecraft.getInstance().level != null) {
            shown.show(Minecraft.getInstance().level);
        }
    }

    /** The rift that falls shut over a caught creature: three blocks wide to each side, a seventh less with every tick. */
    public static void capture(Vec3 at) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            new Rift(level, at).show();
        }
    }

    /** A wisp of an orb of light. An orb lights the dark, so it is seen at every particle setting, and from as far as its light. */
    public static void orb(Level level, Vec3 at, int colour, boolean dark) {
        if (ThaumicLegacyApi.clientLook().particlesShown(at.x, at.y, at.z)) {
            ThaumicLegacyApi.effects().wisp(level, at, Vec3.ZERO, colour, 0.5f, 0f, dark, false);
        } else if (level instanceof ClientLevel shown && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(at) < FAR * FAR) {
            Minecraft.getInstance().particleEngine.add(new Orb(shown, at, dark).colour(colour).life(36 + level.random.nextInt(16)));
        }
    }

    private static final class Orb extends EffectParticle {
        private final float full;

        private Orb(ClientLevel level, Vec3 at, boolean dark) {
            super(level, at.x, at.y, at.z, LegacyTextures.PARTICLES, !dark);
            full = 0.25f * (1 + level.random.nextFloat());
            region(0, 0.875f, 0.125f, 1).alpha(0.5f, 0, 0);
        }

        /** Swells to the middle of its life and back. */
        @Override
        protected float sizeAt(float time) {
            return full * (1 - Math.abs(2 * time / getLifetime() - 1));
        }
    }

    private static final class Rift extends EffectParticle {
        private static final ResourceLocation PORTAL = new ResourceLocation(ThaumicLegacyApi.MOD_ID, "textures/misc/eldritch_portal.png");
        private static final double SHRINK = Math.log(1.15);

        private Rift(ClientLevel level, Vec3 at) {
            super(level, at.x, at.y, at.z, PORTAL, false);
            cells(16, 1, 0, 16, 1).life(40);
        }

        @Override
        protected float sizeAt(float time) {
            return 3f * (float) Math.exp(-SHRINK * time);
        }

        /** Faint while it is wide, thicker as it draws together. */
        @Override
        protected float alphaAt(float time) {
            return Math.min(0.6f, 0.1f * (float) Math.exp(SHRINK * time));
        }
    }
}
