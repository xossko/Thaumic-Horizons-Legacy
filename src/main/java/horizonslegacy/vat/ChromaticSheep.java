package horizonslegacy.vat;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

/** A sheep whose fleece runs through every colour (Thaumic Horizons' EntityChromaticSheep). */
public class ChromaticSheep extends Sheep {
    private static final int COLOUR_TIME = 30;
    /** What a player sees: the fleece takes a colour's whole time to run into the next one. */
    private DyeColor before = DyeColor.WHITE;
    private DyeColor now = DyeColor.WHITE;
    private int changedAt = -COLOUR_TIME;

    public ChromaticSheep(EntityType<? extends ChromaticSheep> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % COLOUR_TIME == 0) {
            setColor(DyeColor.byId((getColor().getId() + 1) % DyeColor.values().length));
        }
        if (level().isClientSide && getColor() != now) {
            before = tickCount <= 1 ? getColor() : now;
            now = getColor();
            changedAt = tickCount;
        }
    }

    /** The colour its fleece is drawn in: red, green and blue from 0 to 1. */
    public float[] shownColour(float partialTick) {
        float run = Mth.clamp((tickCount + partialTick - changedAt) / COLOUR_TIME, 0f, 1f);
        float[] from = getColorArray(before);
        float[] to = getColorArray(now);
        return new float[] {Mth.lerp(run, from[0], to[0]), Mth.lerp(run, from[1], to[1]), Mth.lerp(run, from[2], to[2])};
    }
}
