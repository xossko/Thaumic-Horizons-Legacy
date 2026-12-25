package horizonslegacy.focus;

import horizonslegacy.core.Effects;
import horizonslegacy.focus.client.FocusParticles;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.wand.CastPose;
import thaumiclegacy.api.wand.FocusBase;

/** A focus held like a bow, with a beam that reaches ten blocks. Each player's progress is kept on both sides: the client only predicts. */
abstract class BeamFocus<W> extends FocusBase {
    static final double RANGE = 10;
    /** How far beside a creature the look may pass. */
    private static final double GRACE = 0.8;

    private final Map<Player, W> onClient = new WeakHashMap<>();
    private final Map<Player, W> onServer = new WeakHashMap<>();

    BeamFocus(Properties properties, int colour, AspectList cost, boolean perTick) {
        super(properties, colour, cost, perTick);
    }

    /** How far a player who has just begun is. */
    abstract W begin();

    final W progress(Player player) {
        return (player.level().isClientSide ? onClient : onServer).computeIfAbsent(player, p -> begin());
    }

    final Map<Player, W> clientProgress() {
        return onClient;
    }

    final void forget(Player player) {
        (player.level().isClientSide ? onClient : onServer).remove(player);
    }

    @Override
    public boolean held(ItemStack focus) {
        return true;
    }

    @Override
    public CastPose pose(ItemStack focus) {
        return CastPose.CHARGE;
    }

    /** Whether this side decides over the use: the server, and the player's own client for a prediction. */
    static boolean decides(Level level, Player player) {
        return !level.isClientSide || player.isLocalPlayer();
    }

    /** The nearest entity along the look, a little beside it too, with nothing between it and the player's eyes. */
    @Nullable
    static Entity pointed(Player player, Predicate<Entity> wanted) {
        Vec3 eye = player.getEyePosition();
        Vec3 way = player.getLookAngle().scale(RANGE);
        Entity nearest = null;
        double least = Double.MAX_VALUE;
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().expandTowards(way).inflate(1.1))) {
            AABB box = entity.getBoundingBox().inflate(Math.max(GRACE, entity.getPickRadius()));
            double distance = box.contains(eye) ? 0 : box.clip(eye, eye.add(way)).map(eye::distanceToSqr).orElse(Double.MAX_VALUE);
            if (distance < least && entity.isAlive() && !entity.isSpectator() && !entity.isPassengerOfSameVehicle(player) && wanted.test(entity)
                    && player.level().clip(new ClipContext(eye, entity.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                            .getType() == HitResult.Type.MISS) {
                nearest = entity;
                least = distance;
            }
        }
        return nearest;
    }

    /** The block or the still liquid along the look, or null. */
    @Nullable
    static BlockHitResult block(Player player) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(RANGE)), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.SOURCE_ONLY, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    /** Where the beam ends: in the middle of a creature, on a block, or in the air at its reach. */
    static Vec3 end(Player player, @Nullable Entity entity, @Nullable BlockHitResult block) {
        if (entity != null) {
            return entity.getBoundingBox().getCenter();
        }
        return block != null ? block.getLocation() : player.getEyePosition().add(player.getLookAngle().scale(RANGE));
    }

    /** The beam for this tick, on the client that draws it. */
    static void beam(Player player, Vec3 end, @Nullable BlockHitResult block, int colour, int texture, boolean outward, float width, int impact) {
        if (player.level().isClientSide) {
            FocusParticles.BeamEnd shown = block == null ? new FocusParticles.BeamEnd(end, width) : FocusParticles.onBlock(player, block, width);
            Effects.service().wandBeam(player, shown.at(), colour, texture, outward, shown.width(), impact);
        }
    }

    static void sound(Level level, Vec3 at, ResourceLocation id, float volume) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(id);
        if (sound != null) {
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, 1f);
        }
    }

    /** Whether the player may change the block there: magic may remove it, the place is theirs to build in and nobody objects to its breaking. */
    static boolean mayChange(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        if (!level.mayInteract(player, pos) || !ThaumicLegacyApi.wands().mayRemoveByMagic(level, pos, state)) {
            return false;
        }
        boolean allowed = ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) >= 0;
        // the event tells the player's client that the block is gone, and a listener may have changed it
        player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
        return allowed && level.getBlockState(pos) == state;
    }
}
