package horizonslegacy.vat;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;

/** A wolf that gathers vis from the moon for the wands and vis amulets of the people near it (Thaumic Horizons' EntityLunarWolf). */
public class LunarWolf extends Wolf {
    public LunarWolf(EntityType<? extends LunarWolf> type, Level level) {
        super(type, level);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // from every seventh tick under a new moon to every third under a full one
        if (!level().isDay() && tickCount % (int) (7 - level().getMoonBrightness() * 4) == 0) {
            VisGift.toPeopleRound(this, 1);
        }
    }
}
