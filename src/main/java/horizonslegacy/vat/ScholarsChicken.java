package horizonslegacy.vat;

import horizonslegacy.construct.ConstructContent;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** A chicken that lays eggs full of ink and sheds feathers to write with (Thaumic Horizons' EntityScholarChicken). */
public class ScholarsChicken extends LayingChicken {
    private static final List<Clutch> CLUTCHES = List.of(new Clutch("InkEggTime", ConstructContent.TENEBROUS_EGG, 6000, 6000),
            new Clutch("FeatherTime", () -> Items.FEATHER, 4000, 4000));

    public ScholarsChicken(EntityType<? extends ScholarsChicken> type, Level level) {
        super(type, level, CLUTCHES);
    }
}
