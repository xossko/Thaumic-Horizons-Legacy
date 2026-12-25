package horizonslegacy.planar;

import horizonslegacy.construct.ConstructContent;
import horizonslegacy.focus.Dissolve;
import horizonslegacy.focus.FocusEffects;
import horizonslegacy.focus.Melting;
import horizonslegacy.planar.CloudBlock.Kind;
import horizonslegacy.vat.InfusedCreatures;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;

/** What falls out of a planar cloud while it rains in the overworld (Thaumic Horizons' TileCloud). */
public class CloudBlockEntity extends BlockEntity {
    private static final int LOOK_EVERY = 10;

    /** How many blocks below it the first solid one lies; 0 while there is none. */
    private int down;
    private int untilDrop = -1;
    /** When {@link #fall} was looked up. */
    private long looked = Long.MIN_VALUE;

    public CloudBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.CLOUD_ENTITY.get(), pos, state);
    }

    private Kind kind() {
        return ((CloudBlock) getBlockState().getBlock()).kind();
    }

    /** Ticks from one drop to the next at most, at least half as many; 0 for a cloud that lets nothing fall. */
    private static int pause(Kind kind) {
        return switch (kind) {
            case PLAIN, PLASMA, ACID -> 0;
            case THUNDER -> 120;
            case ALLOY, TUMOROUS -> 480;
            case VIS -> 80;
            case GLYPH -> 360;
            case SPORE -> 280;
            case ANIMUS -> 550;
        };
    }

    /** The first block under a cloud that stops its rain; the cloud's own place when it falls out of the world or onto another cloud. */
    public static BlockPos below(Level level, BlockPos cloud) {
        BlockPos.MutableBlockPos pos = cloud.mutable();
        while (pos.move(Direction.DOWN).getY() >= level.getMinBuildHeight()) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CloudBlock) {
                return cloud;
            }
            if (!state.isAir() && !(state.getBlock() instanceof BaseFireBlock) && !state.getShape(level, pos).isEmpty()) {
                return pos.immutable();
            }
        }
        return cloud;
    }

    /** How many blocks its rain falls to the ground, 0 for none, looked up now and then. For a client. */
    public int fall() {
        long now = level.getGameTime();
        if (looked == Long.MIN_VALUE || now < looked || now - looked >= LOOK_EVERY) {
            looked = now;
            down = worldPosition.getY() - below(level, worldPosition).getY();
        }
        return down;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, CloudBlockEntity cloud) {
        if (raining((ServerLevel) level)) {
            cloud.rain((ServerLevel) level);
        }
    }

    /** Every cloud rains with the overworld, wherever it is. */
    static boolean raining(ServerLevel level) {
        return level.getServer().overworld().isRaining();
    }

    private void rain(ServerLevel level) {
        Kind kind = kind();
        if (down == 0 || (level.getGameTime() + worldPosition.asLong()) % LOOK_EVERY == 0) {
            down = wet(level, kind, worldPosition);
        }
        int pause = pause(kind);
        if (down == 0 || pause == 0) {
            return;
        }
        if (untilDrop < 0) {
            untilDrop = pause;
        }
        if (--untilDrop <= 0) {
            untilDrop = pause / 2 + level.random.nextInt(pause / 2);
            drop(level, kind, worldPosition.below(down));
        }
        setChanged();
    }

    /** Lets a cloud rain on what is under it; how many blocks down the ground lies, 0 for none. */
    static int wet(ServerLevel level, Kind kind, BlockPos cloud) {
        BlockPos ground = below(level, cloud);
        int down = cloud.getY() - ground.getY();
        if (down > 0) {
            boolean warm = level.getBiome(cloud).value().warmEnoughToRain(cloud);
            wet(level, kind, ground, warm);
            for (Entity entity : level.getEntities((Entity) null, new AABB(ground, cloud.offset(1, 0, 1)), Entity::isAlive)) {
                wet(level, kind, entity, warm);
            }
        }
        return down;
    }

    /** What the rain does to the block it falls on. */
    private static void wet(ServerLevel level, Kind kind, BlockPos ground, boolean warm) {
        BlockState state = level.getBlockState(ground);
        BlockPos above = ground.above();
        if (kind == Kind.PLASMA || kind == Kind.ALLOY) {
            heat(level, ground, state);
        } else if (kind == Kind.ACID) {
            corrode(level, ground, state);
        } else if (warm) {
            if (state.getBlock() instanceof FarmBlock) {
                if (state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                    level.setBlockAndUpdate(ground, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
                }
            } else if (level.getBlockState(above).getBlock() instanceof BaseFireBlock) {
                level.removeBlock(above, false);
            } else if (state.is(Blocks.CAULDRON) || state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL) {
                level.setBlockAndUpdate(ground, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL));
            }
        } else if (level.isEmptyBlock(above) && state.isSolidRender(level, ground) && Blocks.SNOW.defaultBlockState().canSurvive(level, above)) {
            level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
        }
    }

    /** Burning rain: what would melt away or burn is on fire, ice and turf melt, explosives go off; stone bears it. */
    private static void heat(ServerLevel level, BlockPos ground, BlockState state) {
        Melting melting = Melting.of(state);
        if (melting == Melting.AWAY || melting == Melting.NOTHING && state.isFlammable(level, ground, Direction.UP)) {
            Melting.burn(level, ground);
            FocusEffects.flames(level, Vec3.atCenterOf(ground), 25);
        } else if (melting != Melting.LAVA) {
            melting.apply(level, ground, null);
        }
    }

    /** Acid rain eats what would melt away or burn, and the turf off its soil. */
    private static void corrode(ServerLevel level, BlockPos ground, BlockState state) {
        Melting melting = Melting.of(state);
        if (melting == Melting.AWAY || melting == Melting.NOTHING && state.isFlammable(level, ground, Direction.UP)) {
            Melting.freeBees(level, ground);
            level.removeBlock(ground, false);
            FocusEffects.dissolving(level, Vec3.atCenterOf(ground), 25);
        } else if (melting == Melting.DIRT) {
            melting.apply(level, ground, null);
        }
    }

    /** What the rain does to a creature in it. */
    private static void wet(ServerLevel level, Kind kind, Entity entity, boolean warm) {
        if (kind == Kind.PLASMA || kind == Kind.ALLOY) {
            entity.setSecondsOnFire(6);
        } else if (kind == Kind.ACID) {
            entity.hurt(Dissolve.source(level), 1);
        } else if (warm) {
            if (entity instanceof EnderMan || entity instanceof Blaze || LegacyIds.Entities.FIRE_BAT.equals(EntityType.getKey(entity.getType()))) {
                entity.hurt(level.damageSources().drown(), 1);
            }
            entity.clearFire();
            if (kind == Kind.SPORE && entity instanceof Cow cow && cow.getType() == EntityType.COW
                    && InfusedCreatures.remade(level, cow, EntityType.MOOSHROOM) instanceof MushroomCow changed) {
                Entity seat = cow.getVehicle();
                cow.discard();
                level.addFreshEntity(changed);
                if (seat != null) {
                    changed.startRiding(seat, true);
                }
                level.sendParticles(ParticleTypes.EXPLOSION, changed.getX(), changed.getY(0.5), changed.getZ(), 1, 0, 0, 0, 0);
            }
        }
    }

    // ---- what falls ----

    private void drop(ServerLevel level, Kind kind, BlockPos ground) {
        RandomSource random = level.random;
        Vec3 at = new Vec3(worldPosition.getX() + random.nextDouble(), worldPosition.getY() - 0.3, worldPosition.getZ() + random.nextDouble());
        switch (kind) {
            case THUNDER -> FiniteLightningBolt.strike(level, ground, down, false);
            case ANIMUS -> FiniteLightningBolt.strike(level, ground, down, true);
            case ALLOY -> release(level, at, new ItemStack(nugget(random.nextInt(75))));
            case TUMOROUS -> release(level, at, new ItemStack(meat(random)));
            case VIS -> {
                List<Aspect> primals = Aspects.primals();
                ThaumicLegacyApi.entities().aspectOrb(level, at, primals.get(random.nextInt(primals.size())), 1);
            }
            case GLYPH -> {
                int worth = random.nextInt(4);
                if (worth > 0) {
                    level.addFreshEntity(new ExperienceOrb(level, at.x, at.y, at.z, worth));
                }
            }
            case SPORE -> grow(level, ground);
            default -> {
            }
        }
    }

    /** An item that the cloud's own fire and acid cannot harm. */
    static void release(ServerLevel level, Vec3 at, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        item.setInvulnerable(true);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    /** A nugget of a metal this game has; of iron in place of one it does not. */
    private static Item nugget(int which) {
        if (which < 6) {
            return Items.GOLD_NUGGET;
        }
        if (which < 12) {
            return metal("silver", LegacyIds.Items.SILVER_NUGGET);
        }
        if (which < 20) {
            return metal("copper", LegacyIds.Items.COPPER_NUGGET);
        }
        if (which < 30) {
            return metal("tin", LegacyIds.Items.TIN_NUGGET);
        }
        if (which < 40) {
            return metal("lead", LegacyIds.Items.LEAD_NUGGET);
        }
        return which < 50 ? ForgeRegistries.ITEMS.getValue(LegacyIds.Items.QUICKSILVER_NUGGET) : Items.IRON_NUGGET;
    }

    private static Item metal(String name, ResourceLocation nugget) {
        boolean known = !ForgeRegistries.ITEMS.tags().getTag(ItemTags.create(new ResourceLocation("forge", "ingots/" + name))).isEmpty();
        return known ? ForgeRegistries.ITEMS.getValue(nugget) : Items.IRON_NUGGET;
    }

    private static Item meat(RandomSource random) {
        return switch (random.nextInt(10)) {
            case 0 -> Items.BEEF;
            case 1 -> Items.PORKCHOP;
            case 2 -> Items.CHICKEN;
            case 3 -> List.of(Items.COD, Items.SALMON, Items.TROPICAL_FISH).get(random.nextInt(3));
            default -> ConstructContent.UNIDENTIFIABLE_MEAT.get();
        };
    }

    // ---- spores ----

    private static void grow(ServerLevel level, BlockPos ground) {
        BlockPos above = ground.above();
        if (!level.isEmptyBlock(above)) {
            return;
        }
        RandomSource random = level.random;
        BlockState state = level.getBlockState(ground);
        if (state.is(Blocks.DIRT)) {
            level.setBlockAndUpdate(ground, (random.nextInt(10) == 0 ? Blocks.MYCELIUM : Blocks.GRASS_BLOCK).defaultBlockState());
            return;
        }
        Block plant = null;
        if (state.getBlock() instanceof FarmBlock) {
            plant = switch (random.nextInt(8)) {
                case 1 -> Blocks.MELON_STEM;
                case 2 -> Blocks.PUMPKIN_STEM;
                case 3 -> Blocks.CARROTS;
                case 4 -> Blocks.POTATOES;
                case 5 -> Blocks.BEETROOTS;
                default -> Blocks.WHEAT;
            };
        } else if (state.is(Blocks.STONE) || state.is(Blocks.MYCELIUM)) {
            plant = random.nextInt(3) == 1 ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM;
        } else if (state.is(Blocks.GRASS_BLOCK)) {
            plant = onGrass(random);
        } else if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)) {
            plant = random.nextInt(10) == 4 ? legacy(LegacyIds.Blocks.CINDERPEARL) : Blocks.CACTUS;
        } else if (state.is(Blocks.SOUL_SAND)) {
            plant = Blocks.NETHER_WART;
        }
        // mushrooms may stand in the light of a cloud: they only have to be on something solid
        if (plant != null && (plant == Blocks.BROWN_MUSHROOM || plant == Blocks.RED_MUSHROOM || plant.defaultBlockState().canSurvive(level, above))) {
            BlockState planted = plant.defaultBlockState();
            if (plant == Blocks.MANGROVE_PROPAGULE) {
                planted = planted.setValue(MangrovePropaguleBlock.AGE, MangrovePropaguleBlock.MAX_AGE); // as set by hand: a younger one drops nothing
            }
            level.setBlock(above, planted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static Block onGrass(RandomSource random) {
        int which = random.nextInt(1000);
        if (which == 666) {
            return legacy(LegacyIds.Blocks.SILVERWOOD_SAPLING);
        }
        if (which < 750) {
            Block[] flowers = {Blocks.GRASS, Blocks.FERN, Blocks.DANDELION, Blocks.POPPY, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET,
                    Blocks.RED_TULIP, Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.SUGAR_CANE};
            return flowers[random.nextInt(flowers.length)];
        }
        if (which < 950) {
            Block[] saplings = {Blocks.OAK_SAPLING, Blocks.SPRUCE_SAPLING, Blocks.BIRCH_SAPLING, Blocks.JUNGLE_SAPLING, Blocks.ACACIA_SAPLING, Blocks.DARK_OAK_SAPLING,
                    Blocks.CHERRY_SAPLING, Blocks.MANGROVE_PROPAGULE};
            return random.nextInt(10) == 0 ? legacy(LegacyIds.Blocks.GREATWOOD_SAPLING) : saplings[random.nextInt(saplings.length)];
        }
        return legacy(which < 975 ? LegacyIds.Blocks.SHIMMERLEAF : LegacyIds.Blocks.VISHROOM);
    }

    private static Block legacy(ResourceLocation id) {
        return ForgeRegistries.BLOCKS.getValue(id);
    }

    /** Its rain is drawn down to the ground. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -Math.max(1, down), 0);
    }

    // ---- saving ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("until_drop", untilDrop);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        untilDrop = tag.contains("until_drop") ? tag.getInt("until_drop") : -1;
    }
}
