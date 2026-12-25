package horizonslegacy.planar.plane;

import com.mojang.serialization.Codec;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** The dimension of the pocket planes: its generator, and what goes on in it every tick. */
public final class PlaneWorld {
    private static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, HorizonsLegacy.MODID);
    private static final DeferredRegister<Codec<? extends BiomeSource>> BIOMES = DeferredRegister.create(Registries.BIOME_SOURCE, HorizonsLegacy.MODID);
    private static final int LOOK_EVERY = 20;
    /** As a beacon does it: given anew every four seconds for eleven, so that healing has its time to come round. */
    private static final int EFFECT_EVERY = 80;
    private static final int EFFECT_TICKS = 220;

    static {
        GENERATORS.register("pocket_planes", () -> PlaneGenerator.CODEC);
        BIOMES.register("pocket_planes", () -> PlaneBiomes.CODEC);
    }

    private PlaneWorld() {
    }

    public static void register(IEventBus modBus) {
        GENERATORS.register(modBus);
        BIOMES.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PlaneWorld::loaded);
        MinecraftForge.EVENT_BUS.addListener(PlaneWorld::serverTick);
        MinecraftForge.EVENT_BUS.addListener(PlaneWorld::playerTick);
        MinecraftForge.EVENT_BUS.addListener(PlaneWorld::loggedIn);
        MinecraftForge.EVENT_BUS.addListener(PlaneWorld::arrived);
        MinecraftForge.EVENT_BUS.addListener(PlaneWorld::reborn);
    }

    private static void loaded(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && PocketPlanes.isPocketPlane(level)) {
            if (level.getChunkSource().getGenerator() instanceof PlaneGenerator generator) {
                generator.bind(PocketPlanes.of(level.getServer()));
            }
            level.getWorldBorder().addListener(new OpenBorder(level));
        }
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PocketPlanes.of(event.getServer()).tick(event.getServer());
        }
    }

    /**
     * The planes lie side by side from the middle of their dimension outwards, wherever the overworld's border runs. The game hands that
     * border on to every dimension; here it gives way at once to one no plane can reach: even a tick outside would kill.
     */
    private record OpenBorder(ServerLevel level) implements BorderChangeListener {
        @Override
        public void onBorderSizeSet(WorldBorder border, double size) {
            if (size != WorldBorder.MAX_SIZE) {
                border.setSize(WorldBorder.MAX_SIZE);
            } else {
                show();
            }
        }

        @Override
        public void onBorderSizeLerping(WorldBorder border, double from, double to, long time) {
            border.setSize(WorldBorder.MAX_SIZE);
        }

        @Override
        public void onBorderCenterSet(WorldBorder border, double x, double z) {
            if (x != 0 || z != 0) {
                border.setCenter(0, 0);
            } else {
                show();
            }
        }

        private void show() {
            level.players().forEach(PlaneWorld::showBorder);
        }

        @Override
        public void onBorderSetWarningTime(WorldBorder border, int time) {
        }

        @Override
        public void onBorderSetWarningBlocks(WorldBorder border, int blocks) {
        }

        @Override
        public void onBorderSetDamagePerBlock(WorldBorder border, double damage) {
        }

        @Override
        public void onBorderSetDamageSafeZOne(WorldBorder border, double blocks) {
        }
    }

    /** The game tells everyone of the overworld's border, wherever they are. */
    private static void showBorder(ServerPlayer player) {
        player.connection.send(new ClientboundInitializeBorderPacket(player.level().getWorldBorder()));
    }

    private static void arrived(PlayerEvent.PlayerChangedDimensionEvent event) {
        came(event.getEntity());
    }

    private static void reborn(PlayerEvent.PlayerRespawnEvent event) {
        came(event.getEntity());
    }

    private static void came(Player guest) {
        if (guest instanceof ServerPlayer player && PocketPlanes.isPocketPlane(player.level())) {
            showBorder(player);
        }
    }

    private static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % LOOK_EVERY == 0
                && PocketPlanes.isPocketPlane(player.level()) && player.isAlive()) {
            inside(player, PocketPlanes.of(player.server));
        }
    }

    /** Whoever left the game in a way still has its cooldown, and is not to be taken through on their return. */
    private static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.isOnPortalCooldown()) {
                PocketPlanes.of(player.server).travel().arrived(player);
            }
            came(player);
        }
    }

    private static void inside(ServerPlayer player, PocketPlanes planes) {
        PocketPlane plane = planes.at(player.blockPosition());
        if (plane == null || plane.distance(player.getX(), player.getEyeY(), player.getZ()) > plane.radius() + 1) {
            // through the wall with a pearl, or brought here by something that knows nothing of planes
            if (!player.isSpectator() && !player.isCreative()) {
                if (plane == null) {
                    planes.travel().sendHome(player);
                } else {
                    planes.travel().sendToMiddle(player, plane);
                }
            }
        } else if (player.tickCount % EFFECT_EVERY == 0 && !player.isSpectator()) {
            for (MobEffect effect : plane.traits().effects()) {
                player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, 0, true, false, true));
            }
        }
    }
}
