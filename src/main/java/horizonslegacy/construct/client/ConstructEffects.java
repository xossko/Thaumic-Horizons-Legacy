package horizonslegacy.construct.client;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.construct.AlchemiteFlash;
import horizonslegacy.core.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.fx.EffectParticle;

/** The area's own particles, and what the server's messages show. */
public final class ConstructEffects {
    private static final float WHOLE_BLAST = 10f;

    private ConstructEffects() {
    }

    /** A drop of essentia leaps out of a dynamo over its rings and falls back into the light between them. */
    public static void leap(BlockPos dynamo, int colour) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            new Drop(level, dynamo, colour).show();
        }
    }

    private static final class Drop extends EffectParticle {
        private static final ResourceLocation PICTURE = HorizonsLegacy.id("textures/misc/essentia_drop.png");
        private static final int FLIGHT = 20;
        /** Up a block and down to the middle of the rings within its flight. */
        private static final double LEAP = 0.19;
        private static final float FALL = 0.43f;
        private static final double SPREAD = 0.4;

        private final double outX;
        private final double outZ;

        private Drop(ClientLevel level, BlockPos dynamo, int colour) {
            super(level, dynamo.getX() + 0.5, dynamo.getY() + 0.1, dynamo.getZ() + 0.5, PICTURE, false);
            double heading = random.nextDouble() * 2 * Math.PI;
            double out = SPREAD * Math.sqrt(random.nextDouble());
            outX = Math.cos(heading) * out;
            outZ = Math.sin(heading) * out;
            colour(colour).life(FLIGHT).size(0.036f, 0.02f).alpha(0.7f, 1, 2);
            motion(0, LEAP * (0.9 + 0.2 * random.nextDouble()), 0).gravity(FALL);
        }

        /** Out to its farthest halfway, then back in. */
        @Override
        public void tick() {
            double part = Math.cos(Math.PI * (age + 0.5) / FLIGHT) * Math.PI / FLIGHT;
            xd = outX * part;
            zd = outZ * part;
            super.tick();
        }
    }

    /** A great burst of light over the blast and a small one in place of each block that came apart. */
    public static void flash(AlchemiteFlash flash) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Effects.burst(level, flash.centre(), WHOLE_BLAST);
        for (BlockPos pos : flash.blocks()) {
            Effects.burst(level, Vec3.atCenterOf(pos), 1f);
        }
    }
}
