package horizonslegacy.focus.client;

import horizonslegacy.focus.FocusContent;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The lens of earth: the three by three blocks round the one looked at are drawn as a faint pane, so that one sees what is behind them. No
 * block is changed, on the server or here: only what a chunk section reads while it is drawn anew differs, in vanilla's reader and in
 * Embeddium's. Looking, outlines and mining go on with the blocks that are there.
 */
public final class EvanescentView {
    /** What is drawn at a place, and the light there: a solid block has none of its own, and what is behind it would be black. */
    public record Shown(BlockState state, int sky, int block) {
        public int light(LightLayer layer) {
            return layer == LightLayer.SKY ? sky : block;
        }
    }

    /** Read by the threads that build chunk sections: never changed, only replaced. Null while nothing fades. */
    @Nullable
    private static volatile Long2ObjectMap<Shown> faded;
    @Nullable
    private static ClientLevel level;

    private EvanescentView() {
    }

    /** What to draw at a place in place of its block, or null for the block itself. */
    @Nullable
    public static Shown at(BlockPos pos) {
        return faded == null ? null : at(pos.getX(), pos.getY(), pos.getZ());
    }

    /** The same by the place's coordinates. */
    @Nullable
    public static Shown at(int x, int y, int z) {
        Long2ObjectMap<Shown> now = faded;
        return now == null ? null : now.get(BlockPos.asLong(x, y, z));
    }

    static void tick(@Nullable LocalPlayer player, boolean worn) {
        Minecraft game = Minecraft.getInstance();
        if (game.level != level) {
            level = game.level;
            faded = null;
        }
        if (level == null) {
            return;
        }
        Long2ObjectMap<Shown> before = faded;
        Long2ObjectMap<Shown> now = worn && player != null && game.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? through(level, hit) : null;
        if (before == null ? now == null : before.equals(now)) {
            return;
        }
        faded = now;
        redraw(game, before, now);
        redraw(game, now, before);
    }

    /** The blocks round the one looked at, in the plane of the face looked at. */
    @Nullable
    private static Long2ObjectMap<Shown> through(Level level, BlockHitResult hit) {
        Long2ObjectMap<Shown> found = new Long2ObjectOpenHashMap<>();
        Direction.Axis axis = hit.getDirection().getAxis();
        BlockPos middle = hit.getBlockPos();
        int x = axis == Direction.Axis.X ? 0 : 1;
        int y = axis == Direction.Axis.Y ? 0 : 1;
        int z = axis == Direction.Axis.Z ? 0 : 1;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-x, -y, -z), middle.offset(x, y, z))) {
            BlockState state = level.getBlockState(pos);
            if (fades(level, pos, state)) {
                boolean full = Block.isShapeFullBlock(state.getShape(level, pos));
                found.put(pos.asLong(), new Shown((full ? FocusContent.EVANESCENT.get() : Blocks.AIR).defaultBlockState(), light(level, pos, LightLayer.SKY),
                        light(level, pos, LightLayer.BLOCK)));
            }
        }
        return found.isEmpty() ? null : found;
    }

    /** Not what shines, holds something of its own or stands in a liquid. */
    private static boolean fades(Level level, BlockPos pos, BlockState state) {
        return !state.isAir() && !state.hasBlockEntity() && state.getLightEmission(level, pos) == 0 && state.getFluidState().isEmpty();
    }

    /** The light that would reach there from the places around. */
    private static int light(Level level, BlockPos pos, LightLayer layer) {
        int light = level.getBrightness(layer, pos);
        for (Direction side : Direction.values()) {
            light = Math.max(light, level.getBrightness(layer, pos.relative(side)) - 1);
        }
        return light;
    }

    /** Has the sections built anew where the one view differs from the other. */
    private static void redraw(Minecraft game, @Nullable Long2ObjectMap<Shown> places, @Nullable Long2ObjectMap<Shown> other) {
        if (places == null) {
            return;
        }
        places.forEach((at, shown) -> {
            if (other == null || !shown.equals(other.get(at.longValue()))) {
                BlockPos pos = BlockPos.of(at);
                BlockState state = game.level.getBlockState(pos);
                game.levelRenderer.blockChanged(game.level, pos, state, state, Block.UPDATE_CLIENTS);
            }
        });
    }
}
