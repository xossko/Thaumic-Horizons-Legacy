package horizonslegacy.core;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** A status effect that does nothing itself: the code that cares asks whether a creature has it. */
public class PlainEffect extends MobEffect {
    public PlainEffect(MobEffectCategory category, int colour) {
        super(category, colour);
    }
}
