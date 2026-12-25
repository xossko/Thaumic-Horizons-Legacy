package horizonslegacy.construct;

import net.minecraft.util.Mth;

/** The two rings of a dynamo: started, they rise off the base and then tumble; stopped, they right themselves and sink back. */
public final class DynamoRings {
    private static final float TOP = 0.3f;
    private static final float CLIMB = 0.02f;
    private static final float SPIN = 2f;
    private static final float RIGHTING = 8f;

    private float rise;
    private float oldRise;
    private float turn;
    private float oldTurn;
    private float tilt;
    private float oldTilt;

    void tick(boolean running) {
        // a full turn is taken off both ends, so that the way between them stays short
        float lap = turn >= 360f ? 360f : 0f;
        turn -= lap;
        lap = tilt >= 360f ? 360f : 0f;
        tilt -= lap;
        oldRise = rise;
        oldTurn = turn;
        oldTilt = tilt;
        if (running) {
            if (up()) {
                tilt += SPIN;
            } else {
                rise = Math.min(TOP, rise + CLIMB);
            }
            turn += SPIN;
        } else if (tilt > 0f) {
            tilt = Math.max(0f, tilt - RIGHTING);
        } else {
            rise = Math.max(0f, rise - CLIMB);
        }
    }

    /** Whether the rings float at their full height. */
    public boolean up() {
        return rise >= TOP;
    }

    /** Their height over the base, in blocks. */
    public float rise(float partial) {
        return Mth.lerp(partial, oldRise, rise);
    }

    /** Their turn round the upright, in degrees. */
    public float turn(float partial) {
        return Mth.lerp(partial, oldTurn, turn);
    }

    /** Their turn over, in degrees. */
    public float tilt(float partial) {
        return Mth.lerp(partial, oldTilt, tilt);
    }
}
