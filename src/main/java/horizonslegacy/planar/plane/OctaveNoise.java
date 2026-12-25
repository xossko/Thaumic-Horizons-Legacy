package horizonslegacy.planar.plane;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

/** Layers of noise, each twice as wide and twice as strong as the one before it: hills with small bumps. */
final class OctaveNoise {
    private final ImprovedNoise[] octaves;
    private final int first;

    /** @param first the finest layer kept, which has the scale divided by 2 to this power, and that power's strength */
    OctaveNoise(RandomSource random, int first, int last) {
        this.first = first;
        octaves = new ImprovedNoise[last - first + 1];
        for (int i = 0; i < octaves.length; i++) {
            octaves[i] = new ImprovedNoise(random);
        }
    }

    double at(double x, double y, double z) {
        double sum = 0;
        double strength = 1 << first;
        for (ImprovedNoise octave : octaves) {
            sum += octave.noise(x / strength, y / strength, z / strength) * strength;
            strength *= 2;
        }
        return sum;
    }
}
