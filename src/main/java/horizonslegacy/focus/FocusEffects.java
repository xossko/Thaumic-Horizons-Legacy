package horizonslegacy.focus;

import horizonslegacy.core.Effects;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.focus.client.FocusParticles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What melts, dissolves or is caught, to the eye. From a server level it reaches the players within 32 blocks, on a client it shows at once. */
public final class FocusEffects {
    private static final double SEEN_FROM = 32;
    private static final int MOST = 256;    private static final int GLOW = 0xFF6A18;

    private FocusEffects() {
    }

    /** The pictures a message can name. */
    enum Kind {
        FLAMES, DISSOLVING, CAPTURE
    }

    /** One of the pictures at a place, of so many parts. */
    public record Shown(Kind kind, Vec3 at, int count) {
        void write(FriendlyByteBuf out) {
            out.writeEnum(kind);
            out.writeDouble(at.x);
            out.writeDouble(at.y);
            out.writeDouble(at.z);
            out.writeVarInt(count);
        }

        static Shown read(FriendlyByteBuf in) {
            return new Shown(in.readEnum(Kind.class), new Vec3(in.readDouble(), in.readDouble(), in.readDouble()), Mth.clamp(in.readVarInt(), 0, MOST));
        }

        void receive() {
            FocusParticles.receive(this);
        }

        /** Shows it on this client's level. */
        public void show(Level level) {
            RandomSource random = level.random;
            switch (kind) {
                case FLAMES, DISSOLVING -> {
                    for (int i = 0; i < count; i++) {
                        fly(level, kind, at, spread(random));
                    }
                }
                case CAPTURE -> FocusParticles.capture(at);
            }
        }
    }

    private static Vec3 spread(RandomSource random) {
        return new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).scale(0.25);
    }

    /** One flame, now and then with a glow of the heat, or one cross of violet to pink. */
    private static void fly(Level level, Kind kind, Vec3 at, Vec3 motion) {
        if (kind == Kind.DISSOLVING) {
            FocusParticles.fray(level, at, motion, Effects.service().colourOfType(0, false, level.random));
            return;
        }
        level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, motion.x, motion.y, motion.z);
        if (level.random.nextInt(8) == 0) {
            Effects.service().wisp(level, at, motion.scale(0.3).add(0, 0.02, 0), GLOW, 0.25f, 0f, true, true);
        }
    }

    private static void show(Level level, Shown shown) {
        if (level instanceof ServerLevel server) {
            HorizonsNetwork.near(server, shown.at, SEEN_FROM, shown);
        } else {
            shown.show(level);
        }
    }

    /** Flames bursting out of a place: something melts there. */
    public static void flames(Level level, Vec3 at, int count) {
        show(level, new Shown(Kind.FLAMES, at, Math.min(count, MOST)));
    }

    /** Violet and pink crosses bursting out of a place: something comes apart there. */
    public static void dissolving(Level level, Vec3 at, int count) {
        show(level, new Shown(Kind.DISSOLVING, at, Math.min(count, MOST)));
    }

    /** Blocks that melt, on a client: flames from the sides one can see. */
    public static void melting(Level level, List<BlockPos> blocks) {
        over(level, Kind.FLAMES, blocks, 3, 6, 72);
    }

    /** Blocks that dissolve, on a client: sparkles from the sides one can see. */
    public static void fraying(Level level, List<BlockPos> blocks) {
        over(level, Kind.DISSOLVING, blocks, 7, 15, 110);
    }

    /** A side of a block, by its middle and the way it looks. */
    private record Side(Vec3 middle, Vec3 out) {
    }

    private static void over(Level level, Kind kind, List<BlockPos> blocks, int forEach, int least, int most) {
        Vec3 eye = FocusParticles.eye();
        List<Side> seen = new ArrayList<>();
        for (BlockPos pos : blocks) {
            for (Direction direction : Direction.values()) {
                Vec3 out = Vec3.atLowerCornerOf(direction.getNormal());
                Vec3 middle = Vec3.atCenterOf(pos).add(out.scale(0.5));
                BlockPos beside = pos.relative(direction);
                if (eye.subtract(middle).dot(out) > 0 && !level.getBlockState(beside).isSolidRender(level, beside)) {
                    seen.add(new Side(middle, out));
                }
            }
        }
        if (seen.isEmpty()) {
            return;
        }
        RandomSource random = level.random;
        int count = Mth.clamp(seen.size() * forEach, least, most);
        for (int i = 0; i < count; i++) {
            Side side = seen.get(random.nextInt(seen.size()));
            Vec3 along = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);
            Vec3 at = side.middle.add(along.subtract(side.out.scale(along.dot(side.out)))).add(side.out.scale(0.03));
            leave(level, kind, at, side.out, i % 3 == 0 ? 1 : 0.35);
        }
    }

    /** A creature that melts or dissolves, on a client: the same all over it. */
    public static void melting(Level level, Entity creature, int count) {
        over(level, Kind.FLAMES, creature, count);
    }

    public static void fraying(Level level, Entity creature, int count) {
        over(level, Kind.DISSOLVING, creature, count);
    }

    private static void over(Level level, Kind kind, Entity creature, int count) {
        RandomSource random = level.random;
        AABB box = creature.getBoundingBox();
        for (int i = 0; i < count; i++) {
            double turn = random.nextDouble() * Math.PI * 2;
            Vec3 out = new Vec3(Math.cos(turn), 0, Math.sin(turn));
            Vec3 at = box.getCenter().add(out.x * box.getXsize() / 2, (random.nextDouble() - 0.5) * box.getYsize(), out.z * box.getZsize() / 2);
            leave(level, kind, at, out, 0.6);
        }
    }

    /** One particle that flies off a surface, never into it. */
    private static void leave(Level level, Kind kind, Vec3 at, Vec3 out, double speed) {
        Vec3 motion = spread(level.random);
        double inward = Math.min(0, motion.dot(out));
        fly(level, kind, at, motion.subtract(out.scale(2 * inward)).scale(speed));
    }

    /** The flash of a thing that has come apart. */
    public static void gone(Level level, Vec3 at) {
        Effects.burst(level, at, 1f);
    }

    /** The rift that closes over a creature as it is caught. */
    public static void capture(Level level, Vec3 at) {
        show(level, new Shown(Kind.CAPTURE, at, 1));
    }

    /** Arcs of lightning across a ball round a creature that is being held. */
    public static void holding(Level level, Entity creature, int arcs) {
        AABB box = creature.getBoundingBox();
        double radius = Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()));
        RandomSource random = level.random;
        for (int i = 0; i < arcs; i++) {
            Effects.arc(level, onBall(random, box.getCenter(), radius), onBall(random, box.getCenter(), radius), random.nextFloat() * 0.1f,
                    random.nextFloat() * 0.2f, random.nextFloat() * 0.8f, random.nextFloat());
        }
    }

    private static Vec3 onBall(RandomSource random, Vec3 centre, double radius) {
        double turn = random.nextDouble() * Math.PI * 2;
        double tilt = random.nextDouble() * Math.PI * 2;
        return centre.add(radius * Math.sin(tilt) * Math.cos(turn), radius * Math.sin(tilt) * Math.sin(turn), radius * Math.cos(tilt));
    }
}
