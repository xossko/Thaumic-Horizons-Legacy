package horizonslegacy.vat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Plays Thaumic Legacy's sounds by their ids. */
public final class VatSounds {
    private VatSounds() {
    }

    /** The sound of an id, or null when there is none. */
    @javax.annotation.Nullable
    public static SoundEvent of(ResourceLocation id) {
        return BuiltInRegistries.SOUND_EVENT.get(id);
    }

    public static void play(Level level, BlockPos pos, ResourceLocation id, SoundSource source, float volume, float pitch) {
        SoundEvent sound = of(id);
        if (sound != null) {
            level.playSound(null, pos, sound, source, volume, pitch);
        }
    }

    public static void play(Entity at, ResourceLocation id, float volume, float pitch) {
        SoundEvent sound = of(id);
        if (sound != null) {
            at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, at.getSoundSource(), volume, pitch);
        }
    }
}
