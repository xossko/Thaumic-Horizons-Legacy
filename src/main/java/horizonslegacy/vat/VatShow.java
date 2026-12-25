package horizonslegacy.vat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import horizonslegacy.core.Effects;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;

/**
 * What a client shows of a vat's work: how far the matrix has woken, the hum, runes and lightning of an infusion, the light round a growing
 * creature and the bubbles of essentia. It lives in the vat's block entity and is never saved. (The client half of Thaumic Horizons' TileVat.)
 */
public final class VatShow {
    /** Ticks of an infusion until its halo is whole. */
    public static final int FULL_HALO = 50;
    private static final int HUM = 65;
    private static final int GROWTH_LIGHT = 14184241;
    private static final int BUBBLES = 10;

    private float awake;
    private float wasAwake;
    private int working;
    /** Bubbles that have yet to rise: ticks to go and colour. */
    private final List<int[]> bubbles = new ArrayList<>();

    /** How far the matrix has woken, from 0 to 1. */
    public float awake(float partialTick) {
        return wasAwake + (awake - wasAwake) * partialTick;
    }

    /** The strength of the halo round the matrix, from 0 to 1. */
    public float halo() {
        return Math.min(working, FULL_HALO) / (float) FULL_HALO;
    }

    /** Ticks the infusion has been running. */
    public float working(float partialTick) {
        return working + partialTick;
    }

    /** Essentia came in: it rises through the liquid in bubbles. */
    void essentiaCame(AspectList more) {
        for (Aspect aspect : more.aspects()) {
            for (int i = 0; i < Math.min(more.get(aspect), 8) * BUBBLES; i++) {
                bubbles.add(new int[] {2 + i % BUBBLES * 2, aspect.colour()});
            }
        }
    }

    void tick(VatBlockEntity vat, Level level) {
        BlockPos lid = vat.getBlockPos();
        RandomSource random = level.random;
        wasAwake = awake;
        if (vat.mode() == VatMode.INFUSING) {
            infuse(vat, level, lid, random);
        } else {
            awake = awake < 0.001f ? 0f : awake * 0.9f;
            working = Math.max(0, Math.min(working, FULL_HALO) - 2);
        }
        if (vat.mode() == VatMode.GROWING && vat.creature() != null) {
            Effects.blockSparkles(level, lid.below(), GROWTH_LIGHT, 1);
            Effects.blockSparkles(level, lid.below(2), GROWTH_LIGHT, 1);
        }
        bubbles.removeIf(bubble -> {
            if (--bubble[0] > 0) {
                return false;
            }
            Vec3 at = new Vec3(lid.getX() + 0.5 + spread(random, 0.75), lid.getY() - 2 + random.nextFloat() * 0.3, lid.getZ() + 0.5 + spread(random, 0.75));
            Effects.service().bubble(level, at, bubble[1]);
            return true;
        });
    }

    private void infuse(VatBlockEntity vat, Level level, BlockPos lid, RandomSource random) {
        if (working == 0) {
            hum(level, lid, LegacyIds.Sounds.INFUSERSTART);
        } else if (working % HUM == 0) {
            hum(level, lid, LegacyIds.Sounds.INFUSER);
        }
        working++;
        awake = Math.min(1f, awake + Math.max(awake / 10f, 0.001f));
        Effects.rune(level, lid.below(2), 0.5f + random.nextFloat() * 0.2f, 0.1f, 0.7f + random.nextFloat() * 0.3f, 25, -0.03f);
        if (vat.instability() > 0 && random.nextInt(200) <= vat.instability()) {
            Vec3 matrix = Vec3.atCenterOf(lid.above());
            Effects.nodeBolt(level, matrix, matrix.add(spread(random, 2), spread(random, 2), spread(random, 2)));
        }
    }

    private static void hum(Level level, BlockPos lid, ResourceLocation id) {
        SoundEvent sound = VatSounds.of(id);
        if (sound != null) {
            level.playLocalSound(lid.getX() + 0.5, lid.getY() + 0.5, lid.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5f, 1f, false);
        }
    }

    private static double spread(RandomSource random, double reach) {
        return (random.nextFloat() - random.nextFloat()) * reach;
    }
}
