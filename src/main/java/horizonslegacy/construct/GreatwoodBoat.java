package horizonslegacy.construct;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The greatwood boat: faster than others, and no fall breaks it (Thaumic Horizons' EntityBoatGreatwood). */
public class GreatwoodBoat extends SwiftBoat {
    public GreatwoodBoat(EntityType<? extends GreatwoodBoat> type, Level level) {
        super(type, level, 0.45 / 0.35, ConstructContent.GREATWOOD_BOAT);
    }
}
