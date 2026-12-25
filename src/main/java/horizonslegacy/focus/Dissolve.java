package horizonslegacy.focus;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;

/**
 * Taking things apart into their aspects: the harm Thaumic Legacy's liquid death does, which armour does not stop and which may leave
 * crystallised essentia of what dies of it, and the crystals that a block, an item or a creature leaves.
 */
public final class Dissolve {
    /** Thaumic Legacy's own type of damage, by its data id. */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ThaumicLegacyApi.MOD_ID, "dissolve"));

    private Dissolve() {
    }

    /** The damage, dealt by nobody: a creature does not turn on the one who holds the wand. */
    public static DamageSource source(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
    }

    /** The crystallised essentia of so many things with these aspects: a crystal for each point, in stacks no larger than allowed. */
    public static List<ItemStack> crystals(AspectList aspects, int things) {
        List<ItemStack> made = new ArrayList<>();
        for (Aspect aspect : aspects.aspects()) {
            ItemStack crystal = ThaumicLegacyApi.essentia().crystalEssence(aspect);
            for (int left = aspects.get(aspect) * things; left > 0; left -= crystal.getMaxStackSize()) {
                made.add(crystal.copyWithCount(Math.min(left, crystal.getMaxStackSize())));
            }
        }
        return made;
    }

    /** Leaves the crystals lying at a place, where neither fire nor blast destroys them. Server. */
    public static void scatter(Level level, Vec3 at, AspectList aspects, int things) {
        for (ItemStack crystal : crystals(aspects, things)) {
            ItemEntity lying = new ItemEntity(level, at.x, at.y, at.z, crystal);
            lying.setInvulnerable(true);
            lying.setDefaultPickUpDelay();
            level.addFreshEntity(lying);
        }
    }
}
