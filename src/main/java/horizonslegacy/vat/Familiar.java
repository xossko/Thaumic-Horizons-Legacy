package horizonslegacy.vat;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A witch's cat: it lends vis to the wands and vis amulets of the people near it (Thaumic Horizons' EntityFamiliar). */
public class Familiar extends InfusedCat {
    private static final int GIFT_TIME = 10;
    private static final float GLITTER = 0.09f;

    public Familiar(EntityType<? extends Familiar> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Glitter.round(this, GLITTER, 0);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % GIFT_TIME == 0) {
            VisGift.toPeopleRound(this, 1);
        }
    }
}
