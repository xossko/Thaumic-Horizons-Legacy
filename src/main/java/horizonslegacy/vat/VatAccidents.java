package horizonslegacy.vat;

import horizonslegacy.core.Effects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.research.WarpKind;

/** What goes wrong round a vat: the accidents of an unstable infusion and the bursting of its subject. (From Thaumic Horizons' TileVat.) */
final class VatAccidents {
    /** Accidents are drawn from this many. */
    static final int KINDS = 21;
    private static final double REACH = 10;
    private static final int FLUX_TRIES = 25;

    /** What befalls an item on a pedestal: whether it is lost, and what comes in its place. */
    enum Spill {
        DROP(false), DROP_GOO(false), DROP_GAS(false), LOSE_GOO(true), LOSE_GAS(true), DROP_BLAST(false);

        private final boolean lost;

        Spill(boolean lost) {
            this.lost = lost;
        }
    }

    private VatAccidents() {
    }

    /** One accident of the infusion in this vat, by its number from 0 to 20. */
    static void strike(ServerLevel level, BlockPos vat, List<BlockPos> pedestals, int kind) {
        switch (kind) {
            case 0, 2, 10, 13 -> spill(level, vat, pedestals, Spill.DROP);
            case 6, 17 -> spill(level, vat, pedestals, Spill.DROP_GOO);
            case 1, 11 -> spill(level, vat, pedestals, Spill.DROP_GAS);
            case 3, 8, 14 -> zap(level, vat, false);
            case 5, 16 -> sicken(level, vat, false);
            case 12 -> zap(level, vat, true);
            case 19 -> spill(level, vat, pedestals, Spill.LOSE_GOO);
            case 7 -> spill(level, vat, pedestals, Spill.LOSE_GAS);
            case 4, 15 -> spill(level, vat, pedestals, Spill.DROP_BLAST);
            case 18 -> sicken(level, vat, true);
            case 9 -> blast(level, Vec3.atCenterOf(vat), 1.5f + level.random.nextFloat());
            default -> warp(level, vat);
        }
    }

    private static void blast(ServerLevel level, Vec3 at, float power) {
        level.explode(null, at.x, at.y, at.z, power, Level.ExplosionInteraction.NONE);
    }

    private static List<LivingEntity> near(ServerLevel level, BlockPos vat) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(vat).inflate(REACH), LivingEntity::isAlive);
    }

    private static void zap(ServerLevel level, BlockPos vat, boolean all) {
        for (LivingEntity target : near(level, vat)) {
            Effects.nodeBolt(level, Vec3.atCenterOf(vat), target.position().add(0, target.getBbHeight() / 2, 0));
            target.hurt(level.damageSources().magic(), 4 + level.random.nextInt(4));
            if (!all) {
                return;
            }
        }
    }

    private static void sicken(ServerLevel level, BlockPos vat, boolean all) {
        for (LivingEntity target : near(level, vat)) {
            if (level.random.nextBoolean()) {
                afflict(target, LegacyIds.Effects.TAINT_POISON, 120, false);
            } else {
                afflict(target, LegacyIds.Effects.FLUX_FLU, 2400, true);
            }
            if (!all) {
                return;
            }
        }
    }

    private static void afflict(LivingEntity target, ResourceLocation id, int ticks, boolean incurable) {
        MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id);
        if (effect != null) {
            MobEffectInstance ill = new MobEffectInstance(effect, ticks, 0, incurable, true);
            if (incurable) {
                ill.setCurativeItems(List.of());
            }
            target.addEffect(ill);
        }
    }

    private static void warp(ServerLevel level, BlockPos vat) {
        List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, new AABB(vat).inflate(REACH), LivingEntity::isAlive);
        if (!players.isEmpty()) {
            RandomSource random = level.random;
            ServerPlayer target = players.get(random.nextInt(players.size()));
            if (random.nextFloat() < 0.25f) {
                ThaumicLegacyApi.knowledge().addWarp(target, WarpKind.STICKY, 1);
            } else {
                ThaumicLegacyApi.knowledge().addWarp(target, WarpKind.TEMPORARY, 1 + random.nextInt(5));
            }
        }
    }

    private static void spill(ServerLevel level, BlockPos vat, List<BlockPos> pedestals, Spill kind) {
        List<BlockPos> laden = pedestals.stream().filter(pedestal -> !VatSurroundings.item(level, pedestal).isEmpty()).toList();
        if (laden.isEmpty()) {
            return;
        }
        BlockPos pedestal = laden.get(level.random.nextInt(laden.size()));
        ItemStack stack = ThaumicLegacyApi.pedestals().take(level, pedestal);
        if (!kind.lost) {
            Containers.dropItemStack(level, pedestal.getX(), pedestal.getY() + 1, pedestal.getZ(), stack);
        }
        BlockPos above = pedestal.above();
        switch (kind) {
            case DROP_GOO, LOSE_GOO -> {
                foul(level, above, false);
                level.playSound(null, pedestal, SoundEvents.GENERIC_SWIM, SoundSource.BLOCKS, 0.3f, 1f);
            }
            case DROP_GAS, LOSE_GAS -> {
                foul(level, above, true);
                level.playSound(null, pedestal, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1f);
            }
            case DROP_BLAST -> blast(level, Vec3.atCenterOf(pedestal), 1f);
            default -> {
            }
        }
        Vec3 top = Vec3.atBottomCenterOf(above).add(0, 0.5, 0);
        Effects.service().puff(level, top, new Vec3(0, 0.1, 0), 0xAA55CC, 1f);
        Effects.nodeBolt(level, Vec3.atCenterOf(vat), top);
    }

    /** Fills a place with flux, unless something stands there. */
    private static boolean foul(ServerLevel level, BlockPos at, boolean gas) {
        if (!level.isLoaded(at) || !level.isInWorldBounds(at) || !level.getBlockState(at).isAir()) {
            return false;
        }
        return level.setBlock(at, ThaumicLegacyApi.world().flux(gas, 8), Block.UPDATE_ALL);
    }

    /**
     * A blast that breaks nothing, with flux all round: goo below the floor given, gas from it up. The flux comes when the running
     * work is done: a block whose breaking caused the blast must find its place empty, or it drops nothing.
     */
    static void burst(ServerLevel level, Vec3 centre, int floor, float power) {
        blast(level, centre, power);
        MinecraftServer server = level.getServer();
        server.tell(new TickTask(server.getTickCount(), () -> spread(level, centre, floor)));
    }

    /** Flux in the air round a place: goo below the floor given, gas from it up. */
    static void spread(ServerLevel level, Vec3 centre, int floor) {
        BlockPos middle = BlockPos.containing(centre);
        RandomSource random = level.random;
        for (int i = 0; i < FLUX_TRIES; i++) {
            BlockPos at = middle.offset(random.nextInt(8) - random.nextInt(8), random.nextInt(8) - random.nextInt(8), random.nextInt(8) - random.nextInt(8));
            foul(level, at, at.getY() >= floor);
        }
    }
}
