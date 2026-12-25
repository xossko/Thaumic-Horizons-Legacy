package horizonslegacy.vat;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.recipe.CreatureInfusionRecipe;
import horizonslegacy.recipe.CreatureTrait;
import horizonslegacy.recipe.SelfInfusionRecipe;
import horizonslegacy.recipe.VatRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/**
 * An infusion running in a vat. Every half second it may go wrong, wears its subject down, and draws a unit of essentia or, once it has
 * all of that, works at an item from a pedestal; when nothing is left to take, the subject is changed. It cannot be called off: it ends in
 * success or in death. (The infusion of Thaumic Horizons' TileVat.)
 */
public final class VatInfusion {
    /** Creatures whose mind is too simple to be taught loyalty. */
    static final TagKey<EntityType<?>> SIMPLE_MINDED = TagKey.create(Registries.ENTITY_TYPE, HorizonsLegacy.id("simple_minded"));
    static final int CYCLE = 10;
    private static final int ACCIDENT_CHANCE = 500;
    private static final int MOST_UNREST = 25;
    private static final int SOOTHING_VIS = 100;
    /** Cycles an item takes from its pedestal into the vat. */
    private static final int ITEM_CYCLES = 5;

    private final ResourceLocation recipe;
    @Nullable
    private final UUID worker;
    /** Places, in the recipe's list of items, of those still to be taken. */
    private final List<Integer> left;
    private int instability;
    private int ticks;
    private int itemCycles;
    @Nullable
    private VatSurroundings surroundings;

    private VatInfusion(ResourceLocation recipe, @Nullable UUID worker, List<Integer> left, int instability) {
        this.recipe = recipe;
        this.worker = worker;
        this.left = left;
        this.instability = instability;
    }

    public int instability() {
        return instability;
    }

    // ---- the start ----

    /** Whether the creature can be infused at all. */
    static boolean mayInfuse(@Nullable LivingEntity creature) {
        return creature != null && creature.getMobType() != MobType.UNDEAD && !(creature instanceof Player) && !(creature instanceof AbstractGolem)
                && !(creature instanceof Merchant) && !(creature instanceof Npc) && !creature.getType().is(CreatureInfusionRecipe.REFUSES_TRAITS);
    }

    /** Starts what the items on the pedestals make of the vat's subject, if they make anything the player knows. */
    static boolean start(ServerLevel level, VatBlockEntity vat, Player player) {
        VatSurroundings surroundings = VatSurroundings.scan(level, vat.getBlockPos());
        List<ItemStack> offered = surroundings.offered(level);
        if (offered.isEmpty()) {
            return false;
        }
        VatRecipe recipe;
        if (vat.mode() == VatMode.BODY) {
            recipe = SelfInfusionRecipe.find(level, player, offered).filter(found -> !vat.bodyTraits().contains(found.trait())).orElse(null);
        } else if (vat.mode() == VatMode.IDLE && mayInfuse(vat.creature())) {
            LivingEntity creature = vat.creature();
            recipe = CreatureInfusionRecipe.find(level, player, creature.getType(), offered).filter(found -> suits(creature, found.trait())).orElse(null);
        } else {
            recipe = null;
        }
        if (recipe == null) {
            return false;
        }
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < recipe.components().size(); i++) {
            left.add(i);
        }
        List<Ingredient> components = recipe.components();
        // the pickiest first: an item that only one place takes is not given to a place that takes many
        left.sort(Comparator.comparingInt(i -> components.get(i).getItems().length));
        VatInfusion infusion = new VatInfusion(recipe.getId(), player.getUUID(), left, surroundings.asymmetry() + recipe.instability());
        infusion.surroundings = surroundings;
        vat.clearEssentia();
        vat.demand(recipe.aspects());
        vat.setInfusion(infusion);
        vat.setMode(VatMode.INFUSING, 0);
        VatSounds.play(level, vat.getBlockPos(), LegacyIds.Sounds.CRAFTSTART, SoundSource.BLOCKS, 0.5f, 1f);
        return true;
    }

    /** Whether a creature can still gain a trait; null is no trait. */
    static boolean suits(LivingEntity creature, @Nullable CreatureTrait trait) {
        if (trait == null) {
            return true;
        }
        CreatureInfusions infusions = CreatureInfusions.of(creature);
        return infusions != null && !infusions.has(trait)
                && (trait != CreatureTrait.INSTILLED_LOYALTY || creature instanceof PathfinderMob && !creature.getType().is(SIMPLE_MINDED));
    }

    // ---- the work ----

    void tick(ServerLevel level, VatBlockEntity vat) {
        ticks++;
        if (surroundings == null) {
            surroundings = VatSurroundings.scan(level, vat.getBlockPos());
        } else if (ticks % CYCLE == 0) {
            cycle(level, vat, surroundings);
        }
    }

    private void cycle(ServerLevel level, VatBlockEntity vat, VatSurroundings round) {
        VatRecipe running = level.getRecipeManager().byKey(recipe).map(found -> found instanceof VatRecipe known ? known : null).orElse(null);
        if (running == null || running instanceof SelfInfusionRecipe != (vat.creature() == null)
                || left.stream().anyMatch(i -> i >= running.components().size())) {
            // its recipe is no longer among the world's
            boolean body = vat.creature() == null;
            vat.clearEssentia();
            vat.setInfusion(null);
            vat.setMode(body ? VatMode.BODY : VatMode.IDLE, 0);
            return;
        }
        if (instability > 0 && level.random.nextInt(ACCIDENT_CHANCE) <= instability) {
            VatAccidents.strike(level, vat.getBlockPos(), round.pedestals(), level.random.nextInt(VatAccidents.KINDS));
            if (vat.isRemoved() || vat.infusion() != this) {
                return;
            }
        }
        if (instability > 0 && !vat.harm(instability / 10f / (5f + soothingVis(level, vat.getBlockPos().above())))) {
            return;
        }
        if (!vat.demanded().isEmpty()) {
            if (!vat.drawEssentia()) {
                if (level.random.nextInt(Math.max(1, 100 - running.instability() * 3)) == 0) {
                    instability = Math.min(MOST_UNREST, instability + 1);
                    vat.changed();
                }
                surroundings = null;
            }
        } else if (!left.isEmpty()) {
            takeItem(level, vat, running, round);
        } else {
            finish(level, vat, running);
        }
    }

    /** Vis of earth, water and order from the relays round the matrix protects the subject, as far as all three go. */
    private static int soothingVis(ServerLevel level, BlockPos matrix) {
        int least = SOOTHING_VIS;
        for (String primal : new String[] {"terra", "aqua", "ordo"}) {
            least = Math.min(least, ThaumicLegacyApi.visNetwork().draw(level, matrix, Aspects.get(primal), SOOTHING_VIS));
        }
        return least;
    }

    private void takeItem(ServerLevel level, VatBlockEntity vat, VatRecipe running, VatSurroundings round) {
        for (int i = 0; i < left.size(); i++) {
            Ingredient wanted = running.components().get(left.get(i));
            for (BlockPos pedestal : round.pedestals()) {
                ItemStack there = VatSurroundings.item(level, pedestal);
                if (there.isEmpty() || !wanted.test(there)) {
                    continue;
                }
                if (itemCycles == 0) {
                    itemCycles = ITEM_CYCLES;
                    // crumbs of it fly to the vat as long as it is being taken
                    ThaumicLegacyApi.effects().itemStream(level, Vec3.atBottomCenterOf(pedestal.above()).add(0, 0.15, 0),
                            Vec3.atCenterOf(vat.getBlockPos().below()), there);
                } else if (itemCycles-- <= 1) {
                    itemCycles = 0;
                    ItemStack taken = ThaumicLegacyApi.pedestals().take(level, pedestal);
                    ItemStack rest = taken.getCraftingRemainingItem();
                    if (!rest.isEmpty()) {
                        ThaumicLegacyApi.pedestals().put(level, pedestal, rest);
                    }
                    left.remove(i);
                    vat.changed();
                    return;
                }
                vat.changed();
                return;
            }
        }
        itemCycles = 0;
        // an accident may have thrown the items off, and others may be set down on other pedestals
        surroundings = null;
    }

    private void finish(ServerLevel level, VatBlockEntity vat, VatRecipe running) {
        vat.setInfusion(null);
        vat.clearEssentia();
        if (running instanceof SelfInfusionRecipe self) {
            vat.bodyTraits().add(self.trait());
            vat.setMode(VatMode.BODY, 0);
        } else if (running instanceof CreatureInfusionRecipe change) {
            LivingEntity creature = vat.creature();
            if (change.creature() != null) {
                LivingEntity other = InfusedCreatures.remade(level, creature, change.creature());
                if (other != null) {
                    InfusedCreatures.outgrown(creature, other).forEach(vat::giveOut);
                    creature = other;
                }
            } else {
                CreatureInfusions.add(creature, change.trait(), worker);
            }
            CreatureInfusions infusions = CreatureInfusions.of(creature);
            if (infusions != null) {
                infusions.addCosts(running.aspects());
            }
            if (creature instanceof Mob mob) {
                mob.setPersistenceRequired();
            }
            vat.setCreature(creature);
            vat.setMode(VatMode.IDLE, 0);
        }
        vat.sparkleRainbow();
        VatSounds.play(level, vat.getBlockPos(), LegacyIds.Sounds.WAND, SoundSource.BLOCKS, 0.5f, 1f);
    }

    // ---- saving ----

    CompoundTag save() {
        CompoundTag tag = saveShown();
        tag.putString("recipe", recipe.toString());
        tag.putIntArray("left", left);
        tag.putInt("ticks", ticks);
        tag.putInt("itemCycles", itemCycles);
        if (worker != null) {
            tag.putUUID("worker", worker);
        }
        return tag;
    }

    CompoundTag saveShown() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("instability", instability);
        return tag;
    }

    static VatInfusion load(CompoundTag tag) {
        List<Integer> left = new ArrayList<>();
        for (int i : tag.getIntArray("left")) {
            left.add(i);
        }
        ResourceLocation recipe = ResourceLocation.tryParse(tag.getString("recipe"));
        VatInfusion infusion = new VatInfusion(recipe == null ? HorizonsLegacy.id("unknown") : recipe, tag.hasUUID("worker") ? tag.getUUID("worker") : null, left,
                tag.getInt("instability"));
        infusion.ticks = tag.getInt("ticks");
        infusion.itemCycles = tag.getInt("itemCycles");
        return infusion;
    }
}
