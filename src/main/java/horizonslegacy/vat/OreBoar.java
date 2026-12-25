package horizonslegacy.vat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.Weight;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;

/** A pig that eats cobblestone and digests the metal out of it (Thaumic Horizons' EntityOrePig). */
public class OreBoar extends Pig {
    /** The most a cobblestone is worth, in hundredths of a nugget. */
    private static final int MOST_PER_STONE = 15;
    private static final int NUGGET = 100;

    /** A nugget it may give; one of a metal that this game has no ingot of is left out. */
    private record Find(ResourceLocation nugget, @Nullable String metal, Weight weight) implements WeightedEntry {
        private Find(ResourceLocation nugget, @Nullable String metal, int weight) {
            this(nugget, metal, Weight.of(weight));
        }

        @Override
        public Weight getWeight() {
            return weight;
        }

        private boolean known() {
            return metal == null || !ForgeRegistries.ITEMS.tags().getTag(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/" + metal)))
                    .isEmpty();
        }
    }

    private static final List<Find> FINDS = List.of(new Find(new ResourceLocation("gold_nugget"), null, 6),
            new Find(LegacyIds.Items.SILVER_NUGGET, "silver", 6), new Find(LegacyIds.Items.COPPER_NUGGET, "copper", 8),
            new Find(LegacyIds.Items.TIN_NUGGET, "tin", 10), new Find(LegacyIds.Items.LEAD_NUGGET, "lead", 10),
            new Find(LegacyIds.Items.QUICKSILVER_NUGGET, null, 10), new Find(new ResourceLocation("iron_nugget"), null, 25));

    private int digested;

    public OreBoar(EntityType<? extends OreBoar> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(9, new EatCobblestoneGoal(this));
    }

    /** One cobblestone has gone down. */
    void digest() {
        digested += 1 + random.nextInt(MOST_PER_STONE);
        if (digested >= NUGGET) {
            digested -= NUGGET;
            List<Find> finds = new ArrayList<>(FINDS);
            finds.removeIf(find -> !find.known());
            WeightedRandom.getRandomItem(random, finds).map(find -> ForgeRegistries.ITEMS.getValue(find.nugget()))
                    .ifPresent((Item nugget) -> spawnAtLocation(new ItemStack(nugget), 0.3f));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Digested", digested);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        digested = tag.getInt("Digested");
    }
}
