package horizonslegacy.construct;

import horizonslegacy.HorizonsLegacy;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a block is worth as a golem, by what it is made of (Thaumic Horizons' EnumGolemTHType). A block belongs to the first kind whose
 * tag {@code horizonslegacy:golem/<kind>} holds it; a block in none of them is judged by its sound and by the tool that digs it.
 */
public enum GolemKind {
    GRASS(10, 0, 0.38f, false, 2, 1, 75, 0, 750),
    DIRT(10, 0, 0.38f, false, 1, 1, 75, 0, 500),
    WOOD(20, 6, 0.35f, false, 2, 4, 75, 1, 750),
    PLANT(10, 0, 0.4f, false, 2, 1, 75, 0, 750),
    ROCK(30, 12, 0.32f, true, 2, 16, 100, 3, 1000),
    METAL(35, 15, 0.31f, true, 2, 32, 125, 4, 1250),
    CLOTH(10, 0, 0.4f, false, 2, 1, 75, 0, 750),
    SAND(10, 0, 0.4f, false, 1, 1, 75, 0, 500),
    REDSTONE(20, 9, 0.35f, true, 2, 8, 45, 2, 1000),
    TNT(10, 0, 0.38f, false, 1, 1, 75, 0, 750),
    ICE(20, 6, 0.35f, false, 2, 4, 75, 1, 750),
    CACTUS(20, 6, 0.35f, false, 2, 4, 75, 1, 1000),
    CLAY(25, 9, 0.33f, true, 1, 8, 100, 2, 750),
    CAKE(20, 6, 0.35f, false, 2, 4, 25, 1, 750),
    WEB(15, 6, 0.35f, false, 2, 4, 40, 1, 1000),
    /** No block at all: a golem of the void. */
    VOID(25, 15, 0.4f, true, 2, 8, 20, 3, 0);

    private static final Set<SoundType> METALLIC = Set.of(SoundType.METAL, SoundType.NETHERITE_BLOCK, SoundType.COPPER, SoundType.ANVIL, SoundType.CHAIN);

    public final int health;
    public final int armour;
    public final float speed;
    public final boolean fireResistant;
    /** Upgrade slots of the working golem. */
    public final int slots;
    /** Items the working golem carries at once. */
    public final int carry;
    /** Ticks for one point of health to come back. */
    public final int regeneration;
    public final int strength;
    /** Centivis of each primal a focus pays to animate it. */
    public final int vis;
    private final TagKey<Block> tag = TagKey.create(Registries.BLOCK, HorizonsLegacy.id("golem/" + name().toLowerCase(Locale.ROOT)));

    GolemKind(int health, int armour, float speed, boolean fireResistant, int slots, int carry, int regeneration, int strength, int vis) {
        this.health = health;
        this.armour = armour;
        this.speed = speed;
        this.fireResistant = fireResistant;
        this.slots = slots;
        this.carry = carry;
        this.regeneration = regeneration;
        this.strength = strength;
        this.vis = vis;
    }

    /** Whether it sinks and walks on the ground of a lake, faster there than on land. */
    public boolean heavy() {
        return this == ROCK || this == METAL || this == REDSTONE;
    }

    /** The kind of a block; air is the void. Both sides. */
    @SuppressWarnings("deprecation")
    public static GolemKind of(BlockState state) {
        if (state.isAir()) {
            return VOID;
        }
        if (state.getBlock() instanceof TntBlock) {
            return TNT;
        }
        for (GolemKind kind : values()) {
            if (state.is(kind.tag)) {
                return kind;
            }
        }
        if (METALLIC.contains(state.getSoundType())) {
            return METAL;
        }
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return ROCK;
        }
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return WOOD;
        }
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return DIRT;
        }
        return state.is(BlockTags.MINEABLE_WITH_HOE) ? PLANT : ROCK;
    }
}
