package horizonslegacy.vat;

import horizonslegacy.construct.ConstructContent;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The chicken that lays the golden eggs (Thaumic Horizons' EntityGoldChicken). */
public class GoldenChicken extends LayingChicken {
    private static final List<Clutch> CLUTCHES = List.of(new Clutch("GoldenEggTime", ConstructContent.GOLDEN_EGG, 8000, 8000));
    private static final float GLITTER = 0.15f;

    public GoldenChicken(EntityType<? extends GoldenChicken> type, Level level) {
        super(type, level, CLUTCHES);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Glitter.round(this, GLITTER, 1);
    }
}
