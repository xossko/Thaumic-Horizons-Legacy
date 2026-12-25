package horizonslegacy.planar.plane;

import horizonslegacy.planar.PlanarContent;
import horizonslegacy.planar.PlanarPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The curtains in the walls of the planes: they follow the receptacles outside as soon as the land there is loaded. */
final class PlaneGates {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private PlaneGates() {
    }

    /** Opens and closes the plane's gateways as far as their chunks are there, and asks for the others; whether anything was done. */
    static boolean follow(ServerLevel level, PocketPlane plane) {
        boolean changed = false;
        for (int gate = 0; gate < PocketPlane.GATES; gate++) {
            boolean open = plane.receptacle(gate) != null;
            if (plane.built(gate) == open) {
                continue;
            }
            BlockPos foot = plane.gate(gate);
            if (!PlaneTravel.ready(level, foot)) {
                PlaneTravel.awaken(level, foot);
                continue;
            }
            if (open) {
                open(level, plane, gate, foot);
            } else {
                close(level, gate, foot);
            }
            plane.built(gate, open);
            changed = true;
        }
        return changed;
    }

    private static Direction.Axis along(int gate) {
        return PocketPlane.side(gate).getClockWise().getAxis();
    }

    private static void open(ServerLevel level, PocketPlane plane, int gate, BlockPos foot) {
        Direction outwards = PocketPlane.side(gate);
        Direction aside = outwards.getClockWise();
        BlockState curtain = PlanarContent.PLANAR_PORTAL.get().defaultBlockState().setValue(PlanarPortalBlock.AXIS, along(gate)).setValue(PlanarPortalBlock.GATE, gate);
        int shells = plane.traits().rings().size();
        for (int side = -1; side <= 1; side++) {
            BlockPos column = foot.relative(aside, side);
            // a way through the shells, and a sill to stand on
            for (int in = 1; in <= shells + 2; in++) {
                BlockPos before = column.relative(outwards, -in);
                if (in <= shells + 1) {
                    BlockState sill = level.getBlockState(before.below());
                    if (!sill.isFaceSturdy(level, before.below(), Direction.UP)) {
                        level.setBlock(before.below(), PlaneBlocks.FLOOR, FLAGS);
                    }
                }
                for (int up = 0; up < 3; up++) {
                    if (level.getBlockEntity(before.above(up)) == null) {
                        level.destroyBlock(before.above(up), in > shells);
                    }
                }
            }
            for (int up = 0; up < 3; up++) {
                level.setBlock(column.above(up).relative(outwards), PlaneBlocks.BOUNDARY, FLAGS);
                level.setBlock(column.above(up), curtain, FLAGS);
            }
        }
    }

    private static void close(ServerLevel level, int gate, BlockPos foot) {
        Direction aside = PocketPlane.side(gate).getClockWise();
        for (int side = -1; side <= 1; side++) {
            for (int up = 0; up < 3; up++) {
                level.setBlock(foot.relative(aside, side).above(up), PlaneBlocks.BOUNDARY, FLAGS);
            }
        }
    }
}
