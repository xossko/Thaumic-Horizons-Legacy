package horizonslegacy.vat;

import net.minecraft.world.entity.LivingEntity;

/** A creature an infusion makes of another one. */
public interface InfusedCreature {
    /** Called on the new creature when it has taken over everything the former one saves, before it enters the world. */
    void infusedFrom(LivingEntity former);
}
