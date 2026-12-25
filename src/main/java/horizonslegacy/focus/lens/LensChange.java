package horizonslegacy.focus.lens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumiclegacy.api.LegacyIds;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Putting a carried lens into the headgear one wears and taking it out again (Thaumic Horizons' LensManager). The old lens goes into a lens
 * case that has room, else into the inventory; the new one always leaves room behind it, so no lens is ever lost.
 */
public final class LensChange {
    private static final float VOLUME = 0.3f;

    private LensChange() {
    }

    /** What a player's client asks for: a lens it carries, or null for none. */
    public record Wanted(@Nullable Lens lens) {
        public void write(FriendlyByteBuf out) {
            out.writeByte(lens == null ? -1 : lens.ordinal());
        }

        public static Wanted read(FriendlyByteBuf in) {
            int lens = in.readByte();
            return new Wanted(lens < 0 || lens >= Lens.values().length ? null : Lens.values()[lens]);
        }

        public void receive(ServerPlayer player) {
            if (player.isAlive() && !player.isSpectator() && !(player.containerMenu instanceof LensCaseMenu)) {
                change(player, lens);
            }
        }
    }

    /** A place for one lens. */
    private record Place(Supplier<ItemStack> get, Consumer<ItemStack> set) {
        private boolean free() {
            return get.get().isEmpty();
        }
    }

    /** The lenses carried, one stack of each kind, in the order of the wheel: what the cases and the inventory hold, not what is worn. */
    public static List<ItemStack> carried(Player player) {
        List<ItemStack> found = new ArrayList<>();
        for (Lens lens : Lens.values()) {
            places(player).stream().map(place -> place.get.get()).filter(stack -> Lens.of(stack) == lens).findFirst().ifPresent(found::add);
        }
        return found;
    }

    /** The slots of the cases, the one on the belt first, then those of the inventory. */
    private static List<Place> places(Player player) {
        List<Place> places = new ArrayList<>(inCases(player));
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            int at = slot;
            places.add(new Place(() -> inventory.getItem(at), stack -> inventory.setItem(at, stack)));
        }
        return places;
    }

    private static List<Place> inCases(Player player) {
        List<ItemStack> cases = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> curios.findCurios(stack -> stack.getItem() instanceof LensCaseItem).stream().map(SlotResult::stack)
                .forEach(cases::add));
        player.getInventory().items.stream().filter(stack -> stack.getItem() instanceof LensCaseItem).forEach(cases::add);
        player.getInventory().offhand.stream().filter(stack -> stack.getItem() instanceof LensCaseItem).forEach(cases::add);
        List<Place> places = new ArrayList<>();
        for (ItemStack box : cases) {
            NonNullList<ItemStack> lenses = LensCaseItem.contents(box);
            for (int slot = 0; slot < LensCaseItem.SLOTS; slot++) {
                int at = slot;
                places.add(new Place(() -> lenses.get(at), stack -> {
                    lenses.set(at, stack);
                    LensCaseItem.store(box, lenses);
                }));
            }
        }
        return places;
    }

    /** Puts the lens in, or with null takes out the one there. False when nothing changed: no headgear, no such lens, no room. */
    public static boolean change(ServerPlayer player, @Nullable Lens wanted) {
        ItemStack gear = WornLens.gear(player);
        if (gear.isEmpty()) {
            return false;
        }
        ItemStack old = WornLens.in(gear);
        ItemStack lens = ItemStack.EMPTY;
        if (wanted != null) {
            Place from = places(player).stream().filter(place -> Lens.of(place.get.get()) == wanted).findFirst().orElse(null);
            if (from == null) {
                return false;
            }
            ItemStack stack = from.get.get().copy();
            lens = stack.split(1);
            from.set.accept(stack);
        } else if (old.isEmpty()) {
            return false;
        }
        if (!old.isEmpty()) {
            Place to = places(player).stream().filter(Place::free).findFirst().orElse(null);
            if (to != null) {
                to.set.accept(old);
            } else if (lens.isEmpty()) {
                return false;
            } else {
                player.drop(old, false);
            }
        }
        WornLens.put(gear, lens);
        SoundEvent click = BuiltInRegistries.SOUND_EVENT.get(LegacyIds.Sounds.CAMERATICKS);
        if (click != null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), click, SoundSource.PLAYERS, VOLUME, lens.isEmpty() ? 0.9f : 1f);
        }
        return true;
    }
}
