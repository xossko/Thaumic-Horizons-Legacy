package horizonslegacy.construct;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.planar.FiniteLightningBolt;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.golem.GolemBody;
import thaumiclegacy.api.golem.GolemHooks;

/**
 * Animated golems at work: with a golem core one is a golem of Thaumic Legacy in all but its body, which is of its block still. A
 * body for each kind; the golem's own data is the block and what the focus made of it. Forge's bus.
 */
public final class GolemBodies {
    private static final String BLOCK = "Block";
    private static final String BERSERK = "Berserk";
    private static final String EXPLOSIVE = "Explosive";

    private GolemBodies() {
    }

    /** Common setup. */
    static void register() {
        for (GolemKind kind : GolemKind.values()) {
            ThaumicLegacyApi.golems().register(new GolemBody(id(kind), kind.health, kind.armour, kind.speed, kind.fireResistant, kind.slots, kind.carry,
                    kind.regeneration, kind.strength, kind.heavy(), HOOKS));
        }
    }

    public static ResourceLocation id(GolemKind kind) {
        return HorizonsLegacy.id("golem/" + kind.name().toLowerCase(Locale.ROOT));
    }

    // ---- the golem's data ----

    static CompoundTag data(BlockState body, boolean berserk, boolean explosive) {
        CompoundTag data = new CompoundTag();
        data.put(BLOCK, NbtUtils.writeBlockState(body));
        data.putBoolean(BERSERK, berserk);
        data.putBoolean(EXPLOSIVE, explosive);
        return data;
    }

    /** The block it is made of; air is the void. */
    public static BlockState body(CompoundTag data) {
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), data.getCompound(BLOCK));
    }

    private static void end(ServerLevel level, Entity golem, CompoundTag data) {
        GolemEnd.of(level, golem, body(data), data.getBoolean(EXPLOSIVE));
    }

    // ---- into work ----

    /** Its master, or anybody if it has none, gives a coreless golem a golem core: it stays where it is and works from there. */
    static InteractionResult employ(AnimatedGolem golem, Player player, ItemStack core) {
        boolean master = golem.getOwnerUUID() == null || golem.getOwnerUUID().equals(player.getUUID());
        if (!master || !golem.isAlive() || !ThaumicLegacyApi.golems().isCore(core)) {
            return InteractionResult.PASS;
        }
        if (!(golem.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos home = BlockPos.containing(golem.getX(), golem.getY() - 0.5, golem.getZ());
        PathfinderMob worker = ThaumicLegacyApi.golems().place(level, home, Direction.UP, player, id(GolemKind.of(golem.body())), golem.bodyData(),
                core.copyWithCount(1), null);
        if (worker == null) {
            return InteractionResult.FAIL;
        }
        worker.moveTo(golem.getX(), golem.getY(), golem.getZ(), golem.getYRot(), 0f);
        worker.setYHeadRot(golem.getYHeadRot());
        worker.setCustomName(golem.getCustomName());
        worker.setHealth(golem.getHealth());
        golem.dropLeash(true, true);
        golem.discard();
        if (!player.getAbilities().instabuild) {
            core.shrink(1);
        }
        level.playSound(null, worker, ForgeRegistries.SOUND_EVENTS.getValue(LegacyIds.Sounds.UPGRADE), SoundSource.NEUTRAL, 0.5f, 1f);
        return InteractionResult.CONSUME;
    }

    // ---- what the body does ----

    private static final GolemHooks HOOKS = new GolemHooks() {
        @Override
        public Component name(CompoundTag data) {
            return AnimatedGolem.name(body(data));
        }

        @Override
        public ItemStack item(CompoundTag data, CompoundTag saved) {
            return AnimatedGolemItem.of(data, saved);
        }

        /** Its block stands there again, or it goes up. */
        @Override
        public boolean dismantled(ServerLevel level, PathfinderMob golem, CompoundTag data, @Nullable Player player) {
            end(level, golem, data);
            return true;
        }

        @Override
        public float hurt(PathfinderMob golem, DamageSource source, float amount, CompoundTag data) {
            return blow(golem, body(data), source, amount);
        }

        @Override
        public void hit(PathfinderMob golem, Entity target, CompoundTag data) {
            struck(golem, body(data), target);
        }
    };

    /** What a blow is worth against that body, which pricks the one who strikes a cactus. Server. */
    static float blow(LivingEntity golem, BlockState body, DamageSource source, float amount) {
        Entity attacker = source.getDirectEntity();
        // not against thorns: two such golems would prick each other without end
        if (attacker != null && attacker != golem && body.is(Blocks.CACTUS) && !source.is(DamageTypes.THORNS)) {
            attacker.hurt(golem.damageSources().thorns(golem), golem.getRandom().nextInt(2));
            attacker.playSound(SoundEvents.THORNS_HIT, 0.5f, 1f);
        }
        boolean halved = body.is(AnimatedGolem.HALVES_MAGIC) && (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC));
        return halved ? amount / 2 : amount;
    }

    /** What that body does to those it strikes: cobweb slows them. Server. */
    static void struck(LivingEntity golem, BlockState body, Entity target) {
        if (body.is(Blocks.COBWEB) && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0), golem);
        }
    }

    // ---- events ----

    private static boolean ours(Entity entity) {
        ResourceLocation body = ThaumicLegacyApi.golems().body(entity);
        return body != null && body.getNamespace().equals(HorizonsLegacy.MODID);
    }

    /** Slain, it goes up before it drops what it had, which the blast would take; or it leaves its block once it has dropped that. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void slain(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level && ours(event.getEntity())) {
            LivingEntity golem = event.getEntity();
            CompoundTag data = ThaumicLegacyApi.golems().data(golem);
            boolean bursts = GolemEnd.bursts(body(data), data.getBoolean(EXPLOSIVE));
            if (bursts) {
                end(level, golem, data);
            }
            level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> {
                if (golem.isDeadOrDying() && !golem.isRemoved()) {
                    golem.discard();
                    if (!bursts) {
                        end(level, golem, data);
                    }
                }
            }));
        }
    }

    /** The bolts of a volt slime or a storm cloud do nothing to golems. */
    @SubscribeEvent
    public static void struckByLightning(EntityStruckByLightningEvent event) {
        if (event.getLightning() instanceof FiniteLightningBolt && ours(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
