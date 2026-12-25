package horizonslegacy.vat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * The altar round a vat: its pedestals, and how far they and the stabilisers are from standing in pairs across the vat. (The survey of
 * Thaumic Horizons' TileVat.)
 */
record VatSurroundings(List<BlockPos> pedestals, int asymmetry) {
    private static final int REACH = 12;
    private static final int PEDESTAL_REACH = 8;
    private static final int UP = 5;
    private static final int DOWN = 10;

    static VatSurroundings scan(Level level, BlockPos vat) {
        List<BlockPos> pedestals = new ArrayList<>();
        List<BlockPos> stabilizers = new ArrayList<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                if (x == 0 && z == 0 || !level.hasChunkAt(vat.offset(x, 0, z))) {
                    continue;
                }
                boolean near = Math.abs(x) <= PEDESTAL_REACH && Math.abs(z) <= PEDESTAL_REACH;
                for (int down = -UP; down <= DOWN; down++) {
                    at.set(vat.getX() + x, vat.getY() - down, vat.getZ() + z);
                    BlockState state = level.getBlockState(at);
                    if (state.isAir()) {
                        continue;
                    }
                    if (near && down > 0 && state.hasBlockEntity() && ThaumicLegacyApi.pedestals().isPedestal(level, at)) {
                        pedestals.add(at.immutable());
                        near = false;
                    } else if (ThaumicLegacyApi.world().steadiesInfusion(state)) {
                        stabilizers.add(at.immutable());
                    }
                }
            }
        }
        return new VatSurroundings(pedestals, asymmetry(level, vat, pedestals, stabilizers));
    }

    private static int asymmetry(Level level, BlockPos vat, List<BlockPos> pedestals, List<BlockPos> stabilizers) {
        int sum = 0;
        for (BlockPos pedestal : pedestals) {
            boolean laden = !item(level, pedestal).isEmpty();
            sum += laden ? 3 : 2;
            BlockPos across = across(vat, pedestal);
            if (level.isLoaded(across) && ThaumicLegacyApi.pedestals().isPedestal(level, across)) {
                sum -= laden && !item(level, across).isEmpty() ? 3 : 2;
            }
        }
        float calm = 0;
        for (BlockPos stabilizer : stabilizers) {
            calm += 0.1f;
            BlockPos across = across(vat, stabilizer);
            if (level.isLoaded(across) && ThaumicLegacyApi.world().steadiesInfusion(level.getBlockState(across))) {
                calm -= 0.2f;
            }
        }
        return sum + (int) calm;
    }

    private static BlockPos across(BlockPos vat, BlockPos pos) {
        return new BlockPos(2 * vat.getX() - pos.getX(), pos.getY(), 2 * vat.getZ() - pos.getZ());
    }

    static ItemStack item(Level level, BlockPos pedestal) {
        return level.isLoaded(pedestal) && ThaumicLegacyApi.pedestals().isPedestal(level, pedestal)
                ? ThaumicLegacyApi.pedestals().item(level, pedestal) : ItemStack.EMPTY;
    }

    /** The items on the pedestals, empty ones left out. */
    List<ItemStack> offered(Level level) {
        List<ItemStack> offered = new ArrayList<>();
        for (BlockPos pedestal : pedestals) {
            ItemStack stack = item(level, pedestal);
            if (!stack.isEmpty()) {
                offered.add(stack);
            }
        }
        return offered;
    }
}
