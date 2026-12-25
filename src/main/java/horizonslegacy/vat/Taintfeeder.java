package horizonslegacy.vat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;

/** A pig that lives on taint and cleans the land of it (Thaumic Horizons' EntityTaintPig). */
public class Taintfeeder extends Pig {
    public Taintfeeder(EntityType<? extends Taintfeeder> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(9, new EatTaintGoal(this));
    }

    /** Neither taint nor what flux does to one's vis touches it. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !is(effect.getEffect(), LegacyIds.Effects.TAINT_POISON) && !is(effect.getEffect(), LegacyIds.Effects.FLUX_FLU)
                && !is(effect.getEffect(), LegacyIds.Effects.FLUX_PHAGE) && super.canBeAffected(effect);
    }

    private static boolean is(MobEffect effect, ResourceLocation id) {
        return id.equals(ForgeRegistries.MOB_EFFECTS.getKey(effect));
    }
}
