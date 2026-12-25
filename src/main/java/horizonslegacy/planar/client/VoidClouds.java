package horizonslegacy.planar.client;

import horizonslegacy.core.Effects;
import horizonslegacy.planar.VoidBlast;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.fx.EffectParticle;

/** The clouds a {@link VoidBlast} leaves: soft puffs in violet and white and wisps of flux, for as long as an explosion smokes. */
public final class VoidClouds {
    /** From this power on a blast goes on smoking, all round its middle. */
    private static final float LARGE = 2;
    private static final int LASTS = 8;
    private static final int PUFFS = 6;
    private static final int WISPS = 2;
    private static final double SPREAD = 4;
    /** The puff on the effects' sheet: five cells in which it comes apart. */
    private static final int SHEET = 16;
    private static final int PUFF_CELL = 1;
    private static final int PUFF_CELLS = 5;
    private static final int DEEP = 0x5A2A9E;
    private static final int PALE = 0xB48CFF;
    private static final int WHITE = 0xF4ECFF;

    private static final List<VoidClouds> RISING = new ArrayList<>();

    private final VoidBlast blast;
    private int age;

    private VoidClouds(VoidBlast blast) {
        this.blast = blast;
    }

    /** Called when the server tells of a blast. */
    public static void show(VoidBlast blast) {
        RISING.add(new VoidClouds(blast));
    }

    static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !RISING.isEmpty() && !Minecraft.getInstance().isPaused()) {
            RISING.removeIf(clouds -> clouds.rise(level));
        }
    }

    static void forget() {
        RISING.clear();
    }

    /** Whether it is over. */
    private boolean rise(ClientLevel level) {
        boolean large = blast.power() >= LARGE;
        double spread = large ? SPREAD : blast.power() / 2;
        float size = large ? 1 : 0.6f;
        for (int i = 0; i < PUFFS; i++) {
            puff(level, near(level.random, spread), size);
        }
        for (int i = 0; i < WISPS; i++) {
            Vec3 out = near(level.random, spread);
            boolean dark = level.random.nextInt(4) != 0; // by day a light one is a white spot in the sky
            Effects.service().wisp(level, blast.centre().add(out), out.normalize().scale(0.04), dark ? blend(DEEP, PALE, level.random.nextFloat()) : PALE,
                    (dark ? 1.2f : 0.6f) * size, -0.02f, dark);
        }
        return ++age >= (large ? LASTS : 1);
    }

    private static Vec3 near(RandomSource random, double spread) {
        return new Vec3((random.nextDouble() - random.nextDouble()) * spread, (random.nextDouble() - random.nextDouble()) * spread,
                (random.nextDouble() - random.nextDouble()) * spread);
    }

    private void puff(ClientLevel level, Vec3 out, float size) {
        RandomSource random = level.random;
        Vec3 at = blast.centre().add(out);
        Vec3 motion = out.normalize().scale(0.05 + 0.05 * random.nextDouble());
        int ticks = 2 + random.nextInt(2);
        float full = size * (1 + random.nextFloat());
        new EffectParticle(level, at.x, at.y, at.z, LegacyTextures.PARTICLES, false).cells(SHEET, SHEET, PUFF_CELL, PUFF_CELLS, ticks)
                .life(PUFF_CELLS * ticks).colour(random.nextInt(3) == 0 ? WHITE : blend(DEEP, PALE, random.nextFloat())).size(full * 0.5f, full * 1.4f)
                .alpha(0.85f, 1, ticks * 2).turned(random.nextFloat() * 360, random.nextFloat() * 6 - 3).motion(motion.x, motion.y, motion.z).drag(0.9f).show();
    }

    private static int blend(int from, int to, float part) {
        return Effects.rgb(Mth.lerp(part, from >> 16 & 255, to >> 16 & 255) / 255, Mth.lerp(part, from >> 8 & 255, to >> 8 & 255) / 255,
                Mth.lerp(part, from & 255, to & 255) / 255);
    }
}
