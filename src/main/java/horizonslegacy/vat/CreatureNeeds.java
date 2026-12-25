package horizonslegacy.vat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;

/** What the creatures ask of Thaumic Legacy. */
final class CreatureNeeds {
    private CreatureNeeds() {
    }

    static boolean inTaintedLand(Level level, BlockPos pos) {
        return ThaumicLegacyApi.world().columnBiome(level, pos).is(LegacyIds.Biomes.TAINTED_LAND);
    }

    /** Turns the column back into plains if it is tainted land; whether it was. */
    static boolean cleanse(ServerLevel level, BlockPos pos) {
        return inTaintedLand(level, pos) && ThaumicLegacyApi.world().setColumnBiome(level, pos.getX(), pos.getZ(), Biomes.PLAINS);
    }
}
