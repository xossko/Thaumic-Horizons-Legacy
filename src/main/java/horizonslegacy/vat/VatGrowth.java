package horizonslegacy.vat;

import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/**
 * What an empty vat grows: a creature from its blood or its meat, with a stack of nutrients to feed on, and a body without a soul from a
 * corpse effigy. (The cloning of Thaumic Horizons' TileVat.)
 */
public final class VatGrowth {
    /** Ticks a clone takes to grow up. */
    public static final int GROWTH = 800;
    private static final int GROWTH_START = 40;
    private static final int EFFIGY_START = 80;
    /** Victus any clone needs, on top of what its infusions once took. */
    static final int CLONE_VICTUS = 4;
    private static final int EFFIGY_ESSENTIA = 8;
    private static final Map<Item, EntityType<? extends Mob>> MEATS = Map.of(Items.BEEF, EntityType.COW, Items.PORKCHOP, EntityType.PIG, Items.CHICKEN,
            EntityType.CHICKEN, Items.MUTTON, EntityType.SHEEP, Items.RABBIT, EntityType.RABBIT);

    private VatGrowth() {
    }

    static boolean isSample(ItemStack stack) {
        return stack.is(VatContent.CORPSE_EFFIGY.get()) || MEATS.containsKey(stack.getItem())
                || stack.is(VatContent.BLOOD_SAMPLE.get()) && BloodSampleItem.creature(stack) != null
                        && EntityType.by(BloodSampleItem.creature(stack)).isPresent();
    }

    private static boolean isEffigy(ItemStack stack) {
        return stack.is(VatContent.CORPSE_EFFIGY.get());
    }

    /** What a clone of this sample takes. */
    static AspectList price(ItemStack sample) {
        AspectList price = new AspectList().add(Aspects.get("victus"), CLONE_VICTUS);
        CompoundTag creature = BloodSampleItem.creature(sample);
        return creature == null ? price : price.add(CreatureInfusions.costsOf(creature));
    }

    /** An idle vat with no one in it: starts on what was put in. */
    static void begin(VatBlockEntity vat) {
        ItemStack sample = vat.items().getStackInSlot(VatBlockEntity.SAMPLE);
        if (isEffigy(sample)) {
            vat.demand(new AspectList().add(Aspects.get("victus"), EFFIGY_ESSENTIA).add(Aspects.get("sano"), EFFIGY_ESSENTIA));
            vat.setMode(VatMode.EFFIGY, EFFIGY_START);
        } else if (isSample(sample) && !vat.items().getStackInSlot(VatBlockEntity.NUTRIENTS).isEmpty()) {
            vat.demand(price(sample));
            vat.setMode(VatMode.GROWING, GROWTH_START);
        }
    }

    static void grow(VatBlockEntity vat, ServerLevel level) {
        if (vat.creature() != null) {
            if (vat.progress() <= 0) {
                vat.setMode(VatMode.IDLE, 0);
            }
            return;
        }
        ItemStack sample = vat.items().getStackInSlot(VatBlockEntity.SAMPLE);
        if (!isSample(sample) || isEffigy(sample) || vat.items().getStackInSlot(VatBlockEntity.NUTRIENTS).isEmpty()) {
            stop(vat);
            return;
        }
        AspectList price = price(sample);
        if (!price.equals(vat.demanded())) {
            // another sample was put in the place of the first
            vat.demand(price);
        }
        if (vat.progress() > 0 || !vat.isSated()) {
            return;
        }
        LivingEntity clone = clone(sample, level);
        vat.clearEssentia();
        if (clone == null) {
            stop(vat);
            return;
        }
        vat.items().extractItem(VatBlockEntity.SAMPLE, 1, false);
        vat.items().extractItem(VatBlockEntity.NUTRIENTS, 1, false);
        vat.setCreature(clone);
        vat.setMode(VatMode.GROWING, GROWTH);
    }

    @Nullable
    private static LivingEntity clone(ItemStack sample, ServerLevel level) {
        CompoundTag creature = BloodSampleItem.creature(sample);
        LivingEntity clone = creature != null ? CreatureData.create(CreatureData.anonymous(creature), level) : meat(sample).create(level);
        if (clone instanceof TamableAnimal pet) {
            pet.setTame(false);
            pet.setOwnerUUID(null);
            pet.setOrderedToSit(false);
        }
        if (clone instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        return clone;
    }

    private static EntityType<? extends Mob> meat(ItemStack sample) {
        return MEATS.get(sample.getItem());
    }

    static void quicken(VatBlockEntity vat, ServerLevel level) {
        if (!isEffigy(vat.items().getStackInSlot(VatBlockEntity.SAMPLE))) {
            stop(vat);
            return;
        }
        if (vat.progress() > 0 || !vat.isSated()) {
            return;
        }
        VatSounds.play(level, vat.getBlockPos(), LegacyIds.Sounds.WAND, SoundSource.BLOCKS, 1f, level.random.nextFloat());
        vat.sparkle(0xFF2222, 20);
        vat.items().extractItem(VatBlockEntity.SAMPLE, 1, false);
        vat.clearEssentia();
        vat.setBody();
    }

    private static void stop(VatBlockEntity vat) {
        vat.clearEssentia();
        vat.setMode(VatMode.IDLE, 0);
    }
}
