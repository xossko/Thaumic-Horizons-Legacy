package horizonslegacy.planar;

import horizonslegacy.construct.AnimatedGolem;
import horizonslegacy.construct.ConstructContent;
import horizonslegacy.core.Effects;
import horizonslegacy.core.HorizonsConfig;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.planar.plane.PlaneTravel;
import horizonslegacy.planar.plane.PocketPlane;
import horizonslegacy.planar.plane.PocketPlanes;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.WandTarget;

/** A vortex, what it has swallowed and the plane behind it (Thaumic Horizons' TileVortex). */
public class PlanarVortexBlockEntity extends ShownBlockEntity implements WandTarget, AspectContainer {
    /** The beams that hold a vortex still. */
    public static final int BEAMS = 6;
    /** Ticks it takes to open. */
    public static final int OPENING = 50;
    /** Ticks it takes to fall in on itself. */
    public static final int COLLAPSE = 25;
    /** How much strain, a point a tick for each beam it lacks, it bears. */
    private static final int STRAIN = 2400;
    private static final double PULL = 15;
    private static final int BITE = 16;
    /** The places where flux may lie after it, and how far from it. */
    private static final int SPILL = 50;
    private static final int SPILL_REACH = 8;
    /** What a client does with every vortex each tick. */
    public static Consumer<PlanarVortexBlockEntity> view = vortex -> {
    };

    private AspectList aspects = new AspectList();
    private int count;
    private boolean opened;
    private boolean collapsing;
    private boolean steady;
    /** The plane behind it, or -1. */
    private int plane = -1;
    /** What came back out of the void, until a wand asks for it. */
    private final List<ItemStack> kept = new ArrayList<>();
    /** The attenuators whose beams hold it. */
    private final Set<BlockPos> attenuators = new LinkedHashSet<>();
    private int beams;

    public PlanarVortexBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.PLANAR_VORTEX_ENTITY.get(), pos, state);
    }

    // ---- questions ----

    @Override
    public AspectList shownAspects() {
        return new AspectList(aspects);
    }

    /** Its aspects themselves, for reading only. */
    public AspectList aspects() {
        return aspects;
    }

    /** Ticks since it began to open or, when it {@link #collapsing}, to fall in; then the strain it bears. */
    public int count() {
        return count;
    }

    public boolean collapsing() {
        return collapsing;
    }

    /** Whether it needs no beams. */
    public boolean steady() {
        return steady;
    }

    public int beams() {
        return beams;
    }

    /** The number of the plane behind it, or -1. */
    public int plane() {
        return plane;
    }

    public boolean stable() {
        return steady || beams >= BEAMS || level != null && PocketPlanes.isPocketPlane(level);
    }

    // ---- its making ----

    void placed(boolean byPlayer, boolean needsNoBeams) {
        steady = needsNoBeams;
        if (byPlayer) {
            aspects = randomAspects(level.random);
        }
        changed();
    }

    /** One to four aspects, two times in three primal ones. */
    private static AspectList randomAspects(RandomSource random) {
        List<Aspect> primals = Aspects.primals();
        List<Aspect> compounds = Aspects.all().stream().filter(aspect -> !aspect.primal()).toList();
        AspectList made = new AspectList();
        for (int i = random.nextInt(4); i >= 0; i--) {
            List<Aspect> kinds = random.nextInt(3) == 0 ? compounds : primals;
            made.add(kinds.get(random.nextInt(kinds.size())), random.nextInt(30));
        }
        return made;
    }

    /** Gives a vortex just made these aspects. */
    public void open(AspectList from, boolean needsNoBeams) {
        aspects = new AspectList(from);
        steady = needsNoBeams;
        changed();
    }

    // ---- beams ----

    /** An attenuator's beam has reached it. Server. */
    void hold(BlockPos attenuator) {
        if (attenuators.add(attenuator.immutable())) {
            count(attenuators.size());
        }
    }

    /** Lets go of the attenuators that are gone, off or turned away; those in land not loaded still count. */
    private void checkBeams(ServerLevel level) {
        if (attenuators.removeIf(pos -> level.isLoaded(pos)
                && !(level.getBlockEntity(pos) instanceof VortexAttenuatorBlockEntity attenuator && worldPosition.equals(attenuator.target())))) {
            count(attenuators.size());
        }
    }

    private void count(int now) {
        if (beams != now) {
            beams = now;
            changed();
        }
    }

    // ---- every tick ----

    static void clientTick(Level level, BlockPos pos, BlockState state, PlanarVortexBlockEntity vortex) {
        if (vortex.collapsing || vortex.count < OPENING) {
            vortex.count++;
        }
        if (!vortex.collapsing && vortex.count >= OPENING && !vortex.stable()) {
            BlockHitResult hit = vortex.reach(level);
            if (hit != null) {
                BlockPos torn = hit.getBlockPos();
                Effects.service().blockFlight(level, Vec3.atCenterOf(torn), Vec3.atCenterOf(pos), level.getBlockState(torn), torn);
            }
        }
        view.accept(vortex);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, PlanarVortexBlockEntity vortex) {
        vortex.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (collapsing) {
            if (++count > COLLAPSE) {
                vanish(level);
            }
            return;
        }
        boolean within = PocketPlanes.isPocketPlane(level);
        if (within && plane < 0 && level.getGameTime() % 20 == 0) {
            findPlane(level);
        }
        if (count < OPENING) {
            count++;
            setChanged();
            return;
        }
        if (!opened) {
            opened = true;
            if (!steady && !within) {
                swallowDevices(level);
            }
            changed();
        }
        if (level.getGameTime() % 5 == 0) {
            checkBeams(level);
        }
        if (!stable()) {
            devour(level);
        } else if (plane < 0) {
            craft(level, within);
        }
        if (!steady && !within && beams < BEAMS) {
            count += BEAMS - beams;
            setChanged();
            if (count > STRAIN) {
                collapsing = true;
                count = 0;
                changed();
                return;
            }
        }
        if (plane >= 0) {
            carry(level, within);
        }
    }

    /** The vortex in the middle of a plane belongs to it. */
    private void findPlane(ServerLevel level) {
        PocketPlane found = PocketPlanes.of(level.getServer()).at(worldPosition);
        if (found != null && found.vortex().equals(worldPosition)) {
            plane = found.id();
            aspects = found.traits().aspects();
            steady = true;
            opened = true;
            count = Math.max(count, OPENING);
            changed();
        }
    }

    /** As it opens it takes what stands against it, in a flash twice as wide. */
    private void swallowDevices(ServerLevel level) {
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            if (!pos.equals(worldPosition) && !state.isAir() && state.getDestroySpeed(level, pos) >= 0) {
                level.removeBlock(pos, false);
            }
            Effects.burst(level, Vec3.atCenterOf(pos).scale(2).subtract(centre), 4);
        }
    }

    private void vanish(ServerLevel level) {
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        VoidBlast.at(level, centre, 3); // before it drops what it kept, which the blast would take
        level.removeBlock(worldPosition, false);
        Effects.burst(level, centre, 4);
        spill(level);
    }

    /** What it had swallowed is flux now: goo below it, gas beside it and above. */
    private void spill(ServerLevel level) {
        RandomSource random = level.random;
        for (int i = 0; i < SPILL; i++) {
            BlockPos pos = worldPosition.offset(random.nextInt(SPILL_REACH) - random.nextInt(SPILL_REACH), random.nextInt(SPILL_REACH) - random.nextInt(SPILL_REACH),
                    random.nextInt(SPILL_REACH) - random.nextInt(SPILL_REACH));
            if (level.isLoaded(pos) && level.isEmptyBlock(pos)) {
                level.setBlockAndUpdate(pos, ThaumicLegacyApi.world().flux(pos.getY() >= worldPosition.getY(), 8));
            }
        }
    }

    // ---- hunger ----

    private void devour(ServerLevel level) {
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        for (Entity entity : level.getEntities((Entity) null, new AABB(worldPosition).inflate(PULL), PlanarVortexBlockEntity::edible)) {
            if (entity.position().distanceToSqr(centre) < 2 && !entity.isInvulnerable()) {
                if (entity instanceof FallingBlockEntity) {
                    entity.discard();
                    continue;
                }
                entity.hurt(level.damageSources().fellOutOfWorld(), 3 - beams / 2f);
            }
            if (!(entity instanceof Player)) {
                pull(entity);
            }
        }
        for (int bite = 0; bite < 3; bite++) {
            if (beams > 0 && level.random.nextInt(beams) != 0) {
                continue;
            }
            BlockHitResult hit = reach(level);
            if (hit == null) {
                continue;
            }
            BlockState state = level.getBlockState(hit.getBlockPos());
            float hardness = state.getDestroySpeed(level, hit.getBlockPos());
            if (hardness >= 0 && hardness < 10 && ThaumicLegacyApi.wands().mayRemoveByMagic(level, hit.getBlockPos(), state)) {
                level.destroyBlock(hit.getBlockPos(), true);
            }
        }
    }

    private static boolean edible(Entity entity) {
        return entity.isAlive() && !entity.isSpectator() && !(entity instanceof Player player && player.getAbilities().invulnerable);
    }

    /** Draws an entity in, the harder the nearer it is and the fewer the beams. A player is drawn on their own client. */
    public void pull(Entity entity) {
        Vec3 way = Vec3.atCenterOf(worldPosition).subtract(entity.position()).scale(1 / PULL);
        double far = way.length();
        if (far >= 1 || far == 0 || !edible(entity)) {
            return;
        }
        double strength = (1 - far) * (1 - far) * (2 - beams / 3.0) / far;
        entity.setDeltaMovement(entity.getDeltaMovement().add(way.x * strength * 0.15, way.y * strength * 0.25, way.z * strength * 0.15));
        entity.hasImpulse = true;
    }

    /** The first block that a look from the middle to a random place meets; null when none is near enough. */
    @Nullable
    private BlockHitResult reach(Level level) {
        RandomSource random = level.random;
        int x = worldPosition.getX() + random.nextInt(BITE) - random.nextInt(BITE);
        int z = worldPosition.getZ() + random.nextInt(BITE) - random.nextInt(BITE);
        int y = worldPosition.getY() + random.nextInt(BITE) - random.nextInt(BITE);
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return null;
        }
        y = Math.min(y, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
        Vec3 from = Vec3.atCenterOf(worldPosition);
        Vec3 to = Vec3.atCenterOf(new BlockPos(x, y, z));
        BlockHitResult found = BlockGetter.traverseBlocks(from, to, level, (land, pos) -> {
            if (pos.equals(worldPosition) || !land.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                return null;
            }
            BlockState state = land.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) {
                BlockHitResult wet = state.getFluidState().getShape(land, pos).clip(from, to, pos);
                if (wet != null) {
                    return wet;
                }
            }
            return state.isAir() ? null : state.getShape(land, pos).clip(from, to, pos);
        }, land -> null);
        return found != null && found.getBlockPos().distSqr(worldPosition) < BITE * BITE ? found : null;
    }

    // ---- what a stable vortex makes ----

    private void craft(ServerLevel level, boolean within) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition).inflate(1), Entity::isAlive)) {
            ItemStack stack = item.getItem();
            if (is(stack, LegacyIds.Items.PRIMORDIAL_PEARL)) {
                if (HorizonsConfig.pocketPlanes() && !within) {
                    openPlane(level, item);
                    return;
                }
            } else if (stack.is(LegacyIds.ItemTags.VOID_METAL) || stack.is(LegacyIds.ItemTags.FORGE_VOID_INGOTS)) {
                for (int left = stack.getCount(); left > 0;) {
                    ItemStack putty = new ItemStack(PlanarContent.VOID_PUTTY.get());
                    putty.setCount(Math.min(left, putty.getMaxStackSize()));
                    left -= putty.getCount();
                    keep(putty);
                }
                item.discard();
            } else if (stack.is(LegacyIds.ItemTags.SALIS_MUNDUS)) {
                wisps(level);
                useOne(item);
            } else if (stack.is(FocusContent.INERT_CRYSTAL_WAND.get())) {
                keep(FocusContent.crystallineWand());
                useOne(item);
            } else if (stack.is(ConstructContent.GOLEM_ANIMATION_POWDER.get()) && item.getOwner() != null) {
                AnimatedGolem.voidling(level, Vec3.atBottomCenterOf(worldPosition), item.getOwner().getUUID());
                useOne(item);
            }
        }
    }

    private static boolean is(ItemStack stack, net.minecraft.resources.ResourceLocation item) {
        return item.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    /** Takes one of a stack that lies in the world. */
    private static void useOne(ItemEntity item) {
        ItemStack left = item.getItem().copy();
        left.shrink(1);
        if (left.isEmpty()) {
            item.discard();
        } else {
            item.setItem(left);
        }
    }

    private void keep(ItemStack stack) {
        kept.add(stack);
        setChanged();
    }

    private void wisps(ServerLevel level) {
        List<Aspect> kinds = aspects.aspects();
        for (int i = level.random.nextInt(4); i >= 0; i--) {
            ThaumicLegacyApi.entities().wisp(level, Vec3.atCenterOf(worldPosition), kinds.isEmpty() ? null : kinds.get(level.random.nextInt(kinds.size())));
        }
    }

    private void openPlane(ServerLevel level, ItemEntity pearl) {
        Entity thrower = pearl.getOwner();
        String name = pearl.getItem().hasCustomHoverName() ? pearl.getItem().getHoverName().getString() : "";
        useOne(pearl);
        pearl.setInvulnerable(true); // the pearls left over outlast the blast
        RandomSource random = level.random;
        VoidBlast.at(level, Vec3.atLowerCornerOf(worldPosition).add(random.nextFloat(), random.nextFloat(), random.nextFloat()), 1);
        pearl.setInvulnerable(false);
        plane = PocketPlanes.of(level.getServer()).open(level.getServer(), aspects, GlobalPos.of(level.dimension(), worldPosition),
                thrower == null ? "" : thrower.getName().getString(), name).id();
        changed();
    }

    // ---- the way through ----

    private void carry(ServerLevel level, boolean within) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(worldPosition))) {
            if (!PlaneTravel.mayGo(player)) {
                continue;
            }
            PocketPlanes planes = PocketPlanes.of(level.getServer());
            PocketPlane behind = planes.get(plane);
            if (behind == null) {
                plane = -1; // the world's records of the planes are gone
                changed();
                return;
            }
            if (within) {
                planes.travel().leave(player, behind);
            } else {
                planes.travel().enter(player, behind);
            }
        }
    }

    // ---- a wand ----

    /** A wand fetches what the void has given back, a stack at a time. */
    @Override
    public InteractionResult onWand(UseOnContext context) {
        if (level instanceof ServerLevel here) {
            if (!kept.isEmpty()) {
                Vec3 at = Vec3.atCenterOf(worldPosition);
                ItemEntity out = new ItemEntity(here, at.x, at.y, at.z, kept.remove(0));
                out.setDefaultPickUpDelay();
                here.addFreshEntity(out);
                setChanged();
            }
            sound(here, LegacyIds.Sounds.WAND, 0.5f, 0.9f + here.random.nextFloat() * 0.2f);
        }
        return InteractionResult.sidedSuccess(level != null && level.isClientSide);
    }

    void dropKept() {
        for (ItemStack stack : kept) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
        }
        kept.clear();
    }

    // ---- saving and showing ----

    @Override
    protected void saveShown(CompoundTag tag) {
        tag.put("aspects", aspects.save());
        tag.putInt("count", count);
        tag.putBoolean("collapsing", collapsing);
        tag.putBoolean("steady", steady);
        tag.putInt("plane", plane);
        tag.putInt("beams", beams);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("opened", opened);
        tag.putLongArray("attenuators", attenuators.stream().mapToLong(BlockPos::asLong).toArray());
        ListTag items = new ListTag();
        for (ItemStack stack : kept) {
            items.add(stack.save(new CompoundTag()));
        }
        tag.put("kept", items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        aspects = AspectList.load(tag.getList("aspects", Tag.TAG_COMPOUND));
        count = tag.getInt("count");
        collapsing = tag.getBoolean("collapsing");
        steady = tag.getBoolean("steady");
        plane = tag.contains("plane") ? tag.getInt("plane") : -1;
        beams = tag.getInt("beams");
        opened = tag.getBoolean("opened");
        attenuators.clear();
        for (long pos : tag.getLongArray("attenuators")) {
            attenuators.add(BlockPos.of(pos));
        }
        kept.clear();
        for (Tag item : tag.getList("kept", Tag.TAG_COMPOUND)) {
            kept.add(ItemStack.of((CompoundTag) item));
        }
    }
}
