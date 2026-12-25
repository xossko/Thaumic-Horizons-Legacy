package horizonslegacy.compat;

import horizonslegacy.HorizonsLegacy;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import thaumiclegacy.api.aspect.AspectList;

/**
 * Something made in the world and not in a grid, for mods that show recipes. A spawn egg among the stacks stands for its
 * creature.
 *
 * @param at what makes it: a machine, a vortex, a creature; empty for the vat, which is no item
 * @param research the entry that tells of it
 * @param takes one item each
 * @param gives what comes out, each with its variants; none for the body a corpse effigy becomes
 * @param note the name of a line of text that says how it is done, where the pictures do not; empty for none
 */
public record Making(Place place, String name, ItemStack at, String research, List<Ingredient> takes, AspectList aspects,
        List<List<ItemStack>> gives, String note) {
    /** Where things are made. */
    public enum Place {
        SOULS("souls"), VORTEX("vortex"), GROWTH("growth"), CREATURES("creature_goods");

        private final String id;

        Place(String id) {
            this.id = id;
        }

        public ResourceLocation id() {
            return HorizonsLegacy.id(id);
        }
    }

    public ResourceLocation id() {
        return HorizonsLegacy.id(place.id + "/" + name);
    }
}
