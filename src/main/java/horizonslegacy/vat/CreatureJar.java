package horizonslegacy.vat;

import horizonslegacy.soul.LostSoul;
import horizonslegacy.soul.SoulContent;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * The data of a filled soul jar, as an item. A creature is under "Creature" and a soul under "Soul" ({"profession": "minecraft:cleric"}), both
 * inside the item's block entity data, so that a jar set down keeps them without help.
 */
public final class CreatureJar {
    public static final String CREATURE = "Creature";
    public static final String SOUL = "Soul";
    public static final String PROFESSION = "profession";

    /** Where the slots of an animal's chest begin among {@link net.minecraft.world.entity.Entity#getSlot its slots}. */
    private static final int CHEST_SLOTS = 500;

    private CreatureJar() {
    }

    private static CompoundTag contents(ItemStack stack) {
        CompoundTag data = stack.is(SoulContent.SOUL_JAR.get().asItem()) ? BlockItem.getBlockEntityData(stack) : null;
        return data == null ? new CompoundTag() : data;
    }

    private static ItemStack filled(String key, CompoundTag contents) {
        ItemStack jar = new ItemStack(SoulContent.SOUL_JAR.get());
        CompoundTag data = new CompoundTag();
        data.put(key, contents);
        BlockItem.setBlockEntityData(jar, SoulContent.SOUL_JAR_ENTITY.get(), data);
        return jar;
    }

    /**
     * A jar with this creature in it; the creature itself is still where it was. Filled jars among its things are left out: a jar in a jar in
     * a jar would grow until no packet carries it. To catch a creature that is in the world, {@link #take} it, and it loses nothing.
     */
    public static ItemStack of(LivingEntity creature) {
        return of(creature, jar -> {
        });
    }

    /** @param left gets each filled jar that is left out */
    private static ItemStack of(LivingEntity creature, Consumer<ItemStack> left) {
        CompoundTag data = CreatureData.save(creature);
        leaveOutJars(data, left);
        return filled(CREATURE, data);
    }

    /**
     * Takes a creature out of the world and gives the jar with it. Its riders, its lead, what is in its chest and any filled jar it carries stay
     * behind where it stood.
     */
    public static ItemStack take(LivingEntity creature) {
        creature.ejectPassengers();
        creature.stopRiding();
        if (creature instanceof Mob mob && mob.isLeashed()) {
            mob.dropLeash(true, true);
        }
        unload(creature);
        ItemStack jar = creature instanceof LostSoul ? ofSoul(VillagerProfession.NONE) : of(creature, creature::spawnAtLocation);
        creature.discard();
        return jar;
    }

    private static void unload(LivingEntity creature) {
        if (creature instanceof AbstractChestedHorse animal) {
            for (int i = 0; i < animal.getInventoryColumns() * 3; i++) {
                SlotAccess slot = animal.getSlot(CHEST_SLOTS + i);
                creature.spawnAtLocation(slot.get().copy());
                slot.set(ItemStack.EMPTY);
            }
        }
        if (creature instanceof InventoryCarrier carrier) {
            for (int i = 0; i < carrier.getInventory().getContainerSize(); i++) {
                if (hasJar(carrier.getInventory().getItem(i))) {
                    creature.spawnAtLocation(carrier.getInventory().removeItemNoUpdate(i));
                }
            }
        }
        creature.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(things -> {
            for (int i = 0; i < things.getSlots(); i++) {
                if (hasJar(things.getStackInSlot(i))) {
                    creature.spawnAtLocation(things.extractItem(i, things.getStackInSlot(i).getCount(), false));
                }
            }
        });
    }

    /** Whether a stack is a jar with a creature or has one in it, however deep. */
    private static boolean hasJar(ItemStack stack) {
        return stack.hasTag() && hasJar(stack.save(new CompoundTag()));
    }

    private static boolean hasJar(Tag data) {
        if (data instanceof CompoundTag compound) {
            return isJar(compound) || compound.getAllKeys().stream().anyMatch(key -> hasJar(compound.get(key)));
        }
        return data instanceof ListTag list && list.stream().anyMatch(CreatureJar::hasJar);
    }

    /** Whether this is the data of a stack of jars with a creature. */
    private static boolean isJar(CompoundTag stack) {
        return stack.getString("id").equals(SoulContent.SOUL_JAR.getId().toString())
                && stack.getCompound("tag").getCompound(BlockItem.BLOCK_ENTITY_TAG).contains(CREATURE, Tag.TAG_COMPOUND);
    }

    private static void leaveOutJars(Tag data, Consumer<ItemStack> left) {
        if (data instanceof CompoundTag compound) {
            for (String key : List.copyOf(compound.getAllKeys())) {
                if (compound.get(key) instanceof CompoundTag inner && isJar(inner)) {
                    left.accept(ItemStack.of(inner));
                    compound.remove(key);
                } else {
                    leaveOutJars(compound.get(key), left);
                }
            }
        } else if (data instanceof ListTag list) {
            for (int i = list.size() - 1; i >= 0; i--) {
                if (!(list.get(i) instanceof CompoundTag inner) || !isJar(inner)) {
                    leaveOutJars(list.get(i), left);
                    continue;
                }
                left.accept(ItemStack.of(inner));
                if (inner.contains("Slot")) {
                    list.remove(i);
                } else {
                    // the place in the list is the place on the body
                    list.set(i, new CompoundTag());
                }
            }
        }
    }

    /** A jar with a villager's soul. */
    public static ItemStack ofSoul(VillagerProfession profession) {
        CompoundTag soul = new CompoundTag();
        soul.putString(PROFESSION, BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession).toString());
        return filled(SOUL, soul);
    }

    public static boolean holdsCreature(ItemStack stack) {
        return contents(stack).contains(CREATURE, Tag.TAG_COMPOUND);
    }

    public static boolean holdsSoul(ItemStack stack) {
        return contents(stack).contains(SOUL, Tag.TAG_COMPOUND);
    }

    /** The creature in a jar, not in the world yet, or null. */
    @Nullable
    public static LivingEntity creature(ItemStack jar, Level level) {
        return holdsCreature(jar) ? CreatureData.create(contents(jar).getCompound(CREATURE), level) : null;
    }

    /** The name of the creature in a jar: its own, or its kind's. */
    @Nullable
    public static Component creatureName(ItemStack jar) {
        return holdsCreature(jar) ? name(contents(jar).getCompound(CREATURE)) : null;
    }

    static Component name(CompoundTag creature) {
        if (creature.contains("CustomName", Tag.TAG_STRING)) {
            try {
                Component own = Component.Serializer.fromJson(creature.getString("CustomName"));
                if (own != null) {
                    return own;
                }
            } catch (RuntimeException broken) {
                // a name that cannot be read is no name
            }
        }
        return EntityType.byString(creature.getString("id")).map(EntityType::getDescription).orElse(Component.translatable("entity.notFound"));
    }

    /** The profession of the soul in a jar. */
    public static VillagerProfession profession(ItemStack jar) {
        ResourceLocation id = ResourceLocation.tryParse(contents(jar).getCompound(SOUL).getString(PROFESSION));
        return id == null ? VillagerProfession.NONE : BuiltInRegistries.VILLAGER_PROFESSION.get(id);
    }

    /** The villager the soul in a jar becomes in a new body. It has traded once, so that it keeps its profession. */
    @Nullable
    static Villager villager(ItemStack jar, Level level, BlockPos pos) {
        Villager villager = holdsSoul(jar) ? EntityType.VILLAGER.create(level) : null;
        if (villager != null) {
            villager.setVillagerData(new VillagerData(VillagerType.byBiome(level.getBiome(pos)), profession(jar), 1));
            villager.setVillagerXp(1);
            villager.setPersistenceRequired();
        }
        return villager;
    }

    /** Whether this is a warded jar with nothing in it and no label. */
    public static boolean isEmpty(ItemStack stack) {
        var essentia = ThaumicLegacyApi.essentia();
        return essentia.isJar(stack) && !essentia.isVoidJar(stack) && essentia.jarAspect(stack) == null && essentia.jarAmount(stack) == 0
                && essentia.jarLabel(stack) == null;
    }

    public static ItemStack empty() {
        return ThaumicLegacyApi.essentia().jar(null, 0, null, false);
    }
}
