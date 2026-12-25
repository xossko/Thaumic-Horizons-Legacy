package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.player.Player;

/** The soul beacon a player bound themselves to: where they wake when they die, if a body waits below it. Kept through death. */
public final class SoulLink {
    private static final String KEY = "horizonslegacy:soul_beacon";

    private SoulLink() {
    }

    private static CompoundTag kept(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Binds a player to the beacon at a place, in the place of an earlier one. */
    public static void set(Player player, GlobalPos beacon) {
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, beacon).result().ifPresent(tag -> kept(player).put(KEY, tag));
    }

    @Nullable
    public static GlobalPos get(Player player) {
        return GlobalPos.CODEC.parse(NbtOps.INSTANCE, kept(player).getCompound(KEY)).result().orElse(null);
    }
}
