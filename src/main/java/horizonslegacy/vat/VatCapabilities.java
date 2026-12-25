package horizonslegacy.vat;

import horizonslegacy.HorizonsLegacy;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** What living beings were infused with, kept on them as capabilities: attached here, and told to the clients that see them. */
public final class VatCapabilities {
    public static final Capability<CreatureInfusions> CREATURE = CapabilityManager.get(new CapabilityToken<>() {
    });
    public static final Capability<SelfInfusions> SELF = CapabilityManager.get(new CapabilityToken<>() {
    });
    static final ResourceLocation CREATURE_ID = HorizonsLegacy.id("creature_infusions");
    static final ResourceLocation SELF_ID = HorizonsLegacy.id("self_infusions");

    private VatCapabilities() {
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.register(CreatureInfusions.class);
        event.register(SelfInfusions.class);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            add(event, SELF_ID, SELF, new SelfInfusions());
        } else if (event.getObject() instanceof LivingEntity) {
            add(event, CREATURE_ID, CREATURE, new CreatureInfusions());
        }
    }

    /**
     * The holder is never made invalid: Forge itself refuses a creature that was taken from its level, and lets it answer again when a player
     * goes through a portal or comes back from the End. An invalid holder would stay so, and the infusions be lost.
     */
    private static <T extends INBTSerializable<CompoundTag>> void add(AttachCapabilitiesEvent<Entity> event, ResourceLocation id, Capability<T> kind, T value) {
        LazyOptional<T> held = LazyOptional.of(() -> value);
        event.addCapability(id, new ICapabilitySerializable<CompoundTag>() {
            @Override
            public <C> LazyOptional<C> getCapability(Capability<C> asked, @Nullable Direction side) {
                return kind.orEmpty(asked, held);
            }

            @Override
            public CompoundTag serializeNBT() {
                return value.serializeNBT();
            }

            @Override
            public void deserializeNBT(CompoundTag tag) {
                value.deserializeNBT(tag);
            }
        });
    }

    // ---- telling the clients ----

    @SubscribeEvent
    public static void seen(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher) {
            if (event.getTarget() instanceof Player player) {
                SelfInfusions.tell(watcher, player);
            } else if (event.getTarget() instanceof LivingEntity creature) {
                CreatureInfusions infusions = CreatureInfusions.of(creature);
                if (infusions != null && !infusions.traits().isEmpty()) {
                    horizonslegacy.core.HorizonsNetwork.toPlayer(watcher, new CreatureTraitsMessage(creature.getId(), infusions.traits()));
                }
            }
        }
    }

    /** A player who comes into a level, be it at login, through a portal or alive again, is told of their own body. */
    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SelfInfusions.tell(player, player);
        } else if (event.getEntity() instanceof LivingEntity creature && !event.getLevel().isClientSide) {
            LoyalMind.instilIfLoyal(creature);
        }
    }

    /** Coming back from the End makes a new player of the old: the body stays the same. After death it does not. */
    @SubscribeEvent
    public static void copied(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            return;
        }
        Player old = event.getOriginal();
        old.reviveCaps();
        SelfInfusions before = SelfInfusions.of(old);
        SelfInfusions after = SelfInfusions.of(event.getEntity());
        if (before != null && after != null) {
            after.deserializeNBT(before.serializeNBT());
        }
        old.invalidateCaps();
    }
}
