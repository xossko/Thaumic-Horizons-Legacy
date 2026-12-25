package horizonslegacy.vat;

import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.recipe.SelfTrait;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.INBTSerializable;
import thaumiclegacy.api.research.WarpKind;

/**
 * What the body a player lives in was infused with. It is the body's: death ends it, and only a new infused body in a vat gives it again.
 * Known to the player's own client and to those who see the player. (The player's half of Thaumic Horizons' EntityInfusionProperties.)
 */
public final class SelfInfusions implements INBTSerializable<CompoundTag> {
    private final Set<SelfTrait> traits = EnumSet.noneOf(SelfTrait.class);
    /** Warp held by the tumor, by its kind. */
    private final int[] tumor = new int[WarpKind.values().length];
    private boolean climbOff;
    private boolean skinOff;

    @Nullable
    public static SelfInfusions of(Player player) {
        return player.getCapability(VatCapabilities.SELF).orElse(null);
    }

    /** Whether the player's body has this trait. */
    public static boolean has(Player player, SelfTrait trait) {
        SelfInfusions infusions = of(player);
        return infusions != null && infusions.has(trait);
    }

    public boolean has(SelfTrait trait) {
        return traits.contains(trait);
    }

    public Set<SelfTrait> traits() {
        return java.util.Collections.unmodifiableSet(traits);
    }

    /** Gives a player's body more traits; tells whether any was new. */
    public static boolean add(ServerPlayer player, Collection<SelfTrait> more) {
        SelfInfusions infusions = of(player);
        if (infusions == null || !infusions.traits.addAll(more)) {
            return false;
        }
        SelfTraitEvents.applyEffects(player, infusions);
        sync(player);
        return true;
    }

    /** The body is lost, with all it had. The warp of its tumor must have been given back before. */
    static void lose(ServerPlayer player) {
        SelfInfusions infusions = of(player);
        if (infusions != null && !infusions.traits.isEmpty()) {
            SelfTraitEvents.removeEffects(player, infusions);
            infusions.deserializeNBT(new CompoundTag());
            sync(player);
        }
    }

    // ---- the tumor ----

    int tumorWarp(WarpKind kind) {
        return tumor[kind.ordinal()];
    }

    /** All the warp in the tumor. */
    public int tumorWarp() {
        int sum = 0;
        for (int held : tumor) {
            sum += held;
        }
        return sum;
    }

    void addTumorWarp(WarpKind kind, int amount) {
        tumor[kind.ordinal()] += amount;
    }

    // ---- switches ----

    public boolean climbOff() {
        return climbOff;
    }

    void setClimbOff(boolean off) {
        climbOff = off;
    }

    public boolean skinOff() {
        return skinOff;
    }

    void setSkinOff(boolean off) {
        skinOff = off;
    }

    // ---- saving and showing ----

    private SelfTraitsMessage message(Player player) {
        return new SelfTraitsMessage(player.getId(), EnumSet.copyOf(traits), climbOff, skinOff);
    }

    static void sync(ServerPlayer player) {
        SelfInfusions infusions = of(player);
        if (infusions != null && player.connection != null) {
            HorizonsNetwork.toWatchers(player, infusions.message(player));
        }
    }

    static void tell(ServerPlayer watcher, Player seen) {
        SelfInfusions infusions = of(seen);
        if (infusions != null && !infusions.traits.isEmpty()) {
            HorizonsNetwork.toPlayer(watcher, infusions.message(seen));
        }
    }

    /** On a client: the traits as the server tells them. */
    public void show(SelfTraitsMessage told) {
        traits.clear();
        traits.addAll(told.traits());
        climbOff = told.climbOff();
        skinOff = told.skinOff();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (!traits.isEmpty()) {
            ListTag names = new ListTag();
            traits.forEach(trait -> names.add(StringTag.valueOf(trait.id())));
            tag.put("traits", names);
            for (WarpKind kind : WarpKind.values()) {
                tag.putInt("tumor_" + kind.key(), tumorWarp(kind));
            }
            tag.putBoolean("climbOff", climbOff);
            tag.putBoolean("skinOff", skinOff);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        traits.clear();
        for (Tag name : tag.getList("traits", Tag.TAG_STRING)) {
            SelfTrait trait = SelfTrait.byId(name.getAsString());
            if (trait != null) {
                traits.add(trait);
            }
        }
        for (WarpKind kind : WarpKind.values()) {
            tumor[kind.ordinal()] = tag.getInt("tumor_" + kind.key());
        }
        climbOff = tag.getBoolean("climbOff");
        skinOff = tag.getBoolean("skinOff");
    }
}
