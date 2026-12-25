package horizonslegacy.planar.plane;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import horizonslegacy.planar.plane.PlaneTraits.Climate;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;
import org.jetbrains.annotations.Nullable;

/** One biome for each plane, by its climate, and the empty one between them. */
public final class PlaneBiomes extends BiomeSource {
    public static final Codec<PlaneBiomes> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Biome.CODEC.fieldOf("between").forGetter(source -> source.between),
            Codec.simpleMap(Climate.CODEC, Biome.CODEC, net.minecraft.util.StringRepresentable.keys(Climate.values())).fieldOf("climates")
                    .forGetter(source -> source.climates)).apply(fields, fields.stable(PlaneBiomes::new)));

    private final Holder<Biome> between;
    private final Map<Climate, Holder<Biome>> climates;
    @Nullable
    private volatile PocketPlanes planes;

    public PlaneBiomes(Holder<Biome> between, Map<Climate, Holder<Biome>> climates) {
        this.between = between;
        this.climates = Map.copyOf(climates);
    }

    void bind(PocketPlanes planes) {
        this.planes = planes;
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(Stream.of(between), climates.values().stream());
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Sampler sampler) {
        PocketPlanes known = planes;
        int x = QuartPos.toBlock(quartX) + 2;
        int z = QuartPos.toBlock(quartZ) + 2;
        PocketPlane plane = known == null ? null : known.at(x, z);
        if (plane == null) {
            return between;
        }
        BlockPos centre = plane.centre();
        return Mth.square(x - centre.getX()) + Mth.square(z - centre.getZ()) <= Mth.square(plane.radius() + 2)
                ? climates.getOrDefault(plane.traits().climate(), between) : between;
    }
}
