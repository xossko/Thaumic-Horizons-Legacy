package horizonslegacy.construct;

import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.focus.Dissolve;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.node.AuraNode;
import thaumiclegacy.api.node.NodeModifier;
import thaumiclegacy.api.node.NodeType;

/**
 * The blast of alchemite (Thaumic Horizons' ExplosionAlchemite): as far as a blast of size 5 goes, it takes blocks apart into their
 * aspects as crystallised essentia, dissolves creatures and shakes or destroys the aura nodes it touches.
 */
final class AlchemiteExplosion extends Explosion {
    private static final float SIZE = 5f;
    /** Rays go out to each cell of the shell of a cube with this many cells a side, in steps of so many blocks. */
    private static final int CELLS = 16;
    private static final float STEP = 0.3f;
    private static final float LOST_IN_A_STEP = STEP * 0.75f;
    private static final double HARM = 16;
    private static final double SEEN_FROM = 64;
    private static final int HEAP = 4;

    private final ServerLevel level;
    private final Entity source;
    private final Vec3 centre;
    private final ExplosionDamageCalculator strength;
    /** The essentia set free and not yet laid down, with the place of its first crystal. */
    private final Map<Aspect, Heap> heaps = new LinkedHashMap<>();

    private record Heap(BlockPos at, int count) {
    }

    private AlchemiteExplosion(ServerLevel level, Entity source, Vec3 centre) {
        super(level, source, Dissolve.source(level), null, centre.x, centre.y, centre.z, SIZE, false, BlockInteraction.DESTROY);
        this.level = level;
        this.source = source;
        this.centre = centre;
        this.strength = new EntityBasedExplosionDamageCalculator(source);
    }

    /** Sets it off. */
    static void at(ServerLevel level, Entity source, Vec3 centre) {
        AlchemiteExplosion blast = new AlchemiteExplosion(level, source, centre);
        if (!ForgeEventFactory.onExplosionStart(level, blast)) {
            blast.goOff();
        }
    }

    private void goOff() {
        level.gameEvent(source, GameEvent.EXPLODE, centre);
        getToBlow().addAll(reached());
        double reach = SIZE * 2;
        Entity igniter = source instanceof TraceableEntity lit ? lit.getOwner() : null; // whoever lit it is spared
        List<Entity> near = level.getEntities(source, new AABB(centre, centre).inflate(reach + 1), EntitySelector.NO_SPECTATORS.and(entity -> entity != igniter));
        ForgeEventFactory.onExplosionDetonate(level, this, near, reach); // others may save blocks and creatures
        near.forEach(entity -> dissolve(entity, reach));
        List<BlockPos> nodes = getToBlow().stream().filter(this::isNode).toList();
        getToBlow().removeAll(nodes);
        // not vanilla's message of an explosion: that would add its grey smoke
        float pitch = (1f + (level.random.nextFloat() - level.random.nextFloat()) * 0.2f) * 0.7f;
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4f, pitch);
        // what stands on or hangs from others goes before it falls off them, the lower half of a door before the upper
        Comparator<BlockPos> loose = Comparator.comparing(pos -> level.getBlockState(pos).isCollisionShapeFullBlock(level, pos));
        List<BlockPos> order = getToBlow().stream().sorted(loose.thenComparing(BlockPos::getY)).toList();
        List<BlockPos> dissolved = order.stream().filter(this::takeApart).toList();
        heaps.forEach(this::layDown);
        nodes.forEach(this::shake);
        HorizonsNetwork.near(level, centre, SEEN_FROM, AlchemiteFlash.of(centre, dissolved));
    }

    // ---- how far it goes ----

    /** The blocks its rays come to before the blocks on their way have used them up; a node stops no ray and none stops short of it. */
    private Set<BlockPos> reached() {
        Set<BlockPos> found = new HashSet<>();
        int last = CELLS - 1;
        for (int i = 0; i < CELLS * CELLS * CELLS; i++) {
            int x = i % CELLS;
            int y = i / CELLS % CELLS;
            int z = i / CELLS / CELLS;
            boolean shell = x % last == 0 || y % last == 0 || z % last == 0;
            if (shell) {
                ray(new Vec3(2.0 * x / last - 1, 2.0 * y / last - 1, 2.0 * z / last - 1).normalize().scale(STEP), found);
            }
        }
        return found;
    }

    private void ray(Vec3 step, Set<BlockPos> found) {
        Vec3 at = centre;
        for (float left = SIZE * (0.7f + level.random.nextFloat() * 0.6f); left > 0f; left -= LOST_IN_A_STEP) {
            BlockPos pos = BlockPos.containing(at);
            if (!level.isInWorldBounds(pos)) {
                return;
            }
            BlockState state = level.getBlockState(pos);
            if (isNode(pos, state)) {
                found.add(pos);
            } else {
                Optional<Float> resistance = strength.getBlockExplosionResistance(this, level, pos, state, state.getFluidState());
                left -= resistance.map(hard -> (hard + STEP) * STEP).orElse(0f);
                if (left > 0f && !state.isAir() && strength.shouldBlockExplode(this, level, pos, state, left)) {
                    found.add(pos);
                }
            }
            at = at.add(step);
        }
    }

    private boolean isNode(BlockPos pos) {
        return isNode(pos, level.getBlockState(pos));
    }

    private boolean isNode(BlockPos pos, BlockState state) {
        return state.hasBlockEntity() && ThaumicLegacyApi.nodes().at(level, pos) != null;
    }

    // ---- what it does ----

    /** Harms and throws back, the less the farther off and the more is between. */
    private void dissolve(Entity entity, double reach) {
        double far = Math.sqrt(entity.distanceToSqr(centre)) / reach;
        Vec3 away = new Vec3(entity.getX(), entity.getEyeY(), entity.getZ()).subtract(centre);
        if (far > 1 || away.lengthSqr() == 0 || entity.ignoreExplosion()) {
            return;
        }
        away = away.normalize();
        double force = (1 - far) * getSeenPercent(centre, entity);
        entity.hurt(getDamageSource(), (int) ((force * force + force) / 2 * HARM * reach + 1));
        double push = entity instanceof LivingEntity living ? ProtectionEnchantment.getExplosionKnockbackAfterDampener(living, force) : force;
        entity.setDeltaMovement(entity.getDeltaMovement().add(away.scale(push)));
        if (entity instanceof Player player && !player.isSpectator() && !(player.isCreative() && player.getAbilities().flying)) {
            player.hurtMarked = true; // their client moves them: it is told of the push
        }
    }

    /** @return whether crystallised essentia is all it leaves */
    private boolean takeApart(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        AspectList freed = new AspectList();
        if (state.canDropFromExplosion(level, pos, this) && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
            BlockEntity contents = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            for (ItemStack stack : WholeBlock.of(level, pos, state, contents)) {
                AspectList aspects = ThaumicLegacyApi.aspects().of(stack);
                if (aspects.isEmpty() || BlockItem.getBlockEntityData(stack) != null) { // nothing in it, or something inside it
                    Block.popResource(level, pos, stack);
                } else {
                    aspects.asMap().forEach((aspect, amount) -> freed.add(aspect, amount * stack.getCount()));
                }
            }
        }
        state.onBlockExploded(level, pos, this);
        freed.asMap().forEach((aspect, amount) -> pile(aspect, amount, pos));
        return !freed.isEmpty();
    }

    /** Hundreds of blocks leave some dozens of heaps all over the crater, not hundreds of single crystals. */
    private void pile(Aspect aspect, int amount, BlockPos pos) {
        Heap heap = heaps.merge(aspect, new Heap(pos, amount), (old, more) -> new Heap(old.at, old.count + more.count));
        if (heap.count >= HEAP) {
            layDown(aspect, heap);
            heaps.remove(aspect);
        }
    }

    private void layDown(Aspect aspect, Heap heap) {
        Dissolve.scatter(level, Vec3.atCenterOf(heap.at), new AspectList().add(aspect, heap.count), 1);
    }

    /** One node in four bursts into its essentia, one fades, the others lose what steadied them. */
    private void shake(BlockPos pos) {
        AuraNode node = ThaumicLegacyApi.nodes().at(level, pos);
        if (node == null) {
            return;
        }
        switch (fate(level.random)) {
            case BURSTS -> {
                AspectList held = new AspectList();
                node.order().forEach(aspect -> held.add(aspect, node.current(aspect)));
                ThaumicLegacyApi.nodes().explode(level, pos);
                Dissolve.scatter(level, Vec3.atCenterOf(pos), held, 1);
            }
            case FADES -> node.setModifier(NodeModifier.FADING);
            case REELS -> {
                node.setModifier(NodeModifier.NONE);
                node.setType(NodeType.UNSTABLE);
            }
        }
    }

    private enum Fate {
        BURSTS, FADES, REELS
    }

    private static Fate fate(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> Fate.BURSTS;
            case 1 -> Fate.FADES;
            default -> Fate.REELS;
        };
    }
}
