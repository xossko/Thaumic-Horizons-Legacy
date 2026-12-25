package horizonslegacy.focus;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.CreatureJar;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.FocusUpgrade;

/**
 * The focus that takes a creature into a jar (Thaumic Horizons' ItemFocusContainment). Its hold on a creature grows with each tick of the
 * beam and slackens without it; once it is ten times the creature's health the creature is in a warded jar from the player's inventory, so a
 * wounded one is caught sooner.
 */
public class ContainmentFocus extends BeamFocus<ContainmentFocus.Hold> {
    /** Creatures no jar holds: bosses and golems. */
    public static final TagKey<EntityType<?>> UNCONTAINABLE = TagKey.create(Registries.ENTITY_TYPE, HorizonsLegacy.id("uncontainable"));
    private static final float NEEDED = 10;
    private static final int HUM = 24;

    /** The hold on one creature. */
    static final class Hold {
        private static final int NOTHING = -1;
        private int creature = NOTHING;
        private float strength;
        private long at;
        private long humAt;

        private float strength(long now) {
            return Math.max(0, strength - (now - at));
        }

        private float grow(Entity target, long now, int potency) {
            float left = creature == target.getId() ? strength(now) : 0;
            strength = left > 0 ? left + 2 + potency / 3f : 2 + potency / 2f;
            creature = target.getId();
            at = now;
            return strength;
        }
    }

    public ContainmentFocus(Properties properties) {
        super(properties, 0x0073BF, new AspectList().add(Aspects.get("aer"), 10).add(Aspects.get("perditio"), 10), true);
    }

    @Override
    Hold begin() {
        return new Hold();
    }

    @Override
    public ResourceLocation depthSprite() {
        return HorizonsLegacy.id("item/focus_containment_depth");
    }

    @Override
    public List<FocusUpgrade> upgradesAt(ItemStack focus, int rank) {
        return List.of(FocusUpgrade.FRUGAL, FocusUpgrade.POTENCY);
    }

    public static boolean canHold(Entity entity) {
        return entity instanceof Mob && entity.isAlive() && !entity.getType().is(UNCONTAINABLE);
    }

    @Override
    public void heldTick(Level level, Player player, ItemStack wand, ItemStack focus, int ticks) {
        if (decides(level, player)) {
            if (jarSlot(player.getInventory()) < 0) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("message.horizonslegacy.no_jar").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                }
                player.stopUsingItem();
                return;
            }
            if (!canPay(wand, focus, player)) {
                player.stopUsingItem();
                return;
            }
        }
        Entity target = pointed(player, entity -> entity instanceof Mob && entity.isPickable());
        BlockHitResult block = target == null ? block(player) : null;
        boolean hits = target != null || block != null;
        Vec3 end = end(player, target, block);
        beam(player, end, block, 0x4466FF, 2, true, hits ? 2 : 0, hits ? 5 : 0);
        if (target == null) {
            return;
        }
        Hold hold = progress(player);
        long now = level.getGameTime();
        if (!level.isClientSide && now >= hold.humAt) {
            sound(level, end, LegacyIds.Sounds.JACOBS, 0.3f);
            hold.humAt = now + HUM;
        }
        if (!canHold(target) || !pay(level, wand, focus, player)) {
            return;
        }
        Mob creature = (Mob) target;
        float strength = hold.grow(creature, now, ThaumicLegacyApi.wands().focusLevel(wand, FocusUpgrade.POTENCY));
        if (level.isClientSide) {
            FocusEffects.holding(level, creature, arcs(strength, creature));
            return;
        }
        int slow = rank(focus, FocusUpgrades.SLOW);
        if (slow > 0) {
            creature.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slow - 1), player);
        }
        if (strength > creature.getHealth() * NEEDED && player instanceof ServerPlayer holder && take((ServerLevel) level, holder, creature)) {
            forget(player);
        }
    }

    /** More arcs the tighter the hold. */
    private static int arcs(float strength, Mob creature) {
        return Math.min(7, (int) (strength * 2 / Math.max(1, creature.getHealth())) / 3 + 1);
    }

    /** The arcs of holds that slacken: after the beam has left a creature they go on until nothing holds it. */
    public void slacken(Level level) {
        long now = level.getGameTime();
        for (Map.Entry<Player, Hold> each : clientProgress().entrySet()) {
            Hold hold = each.getValue();
            float left = hold.strength(now);
            if (hold.creature != Hold.NOTHING && now > hold.at) {
                if (left > 0 && level.getEntity(hold.creature) instanceof Mob creature && creature.isAlive()) {
                    FocusEffects.holding(level, creature, arcs(left, creature));
                } else {
                    hold.creature = Hold.NOTHING;
                }
            }
        }
    }

    /** The slot of an empty warded jar whose filled one has room, or -1. */
    private static int jarSlot(Inventory inventory) {
        boolean room = inventory.getFreeSlot() >= 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if ((room || stack.getCount() == 1) && CreatureJar.isEmpty(stack)) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean take(ServerLevel level, ServerPlayer player, Mob creature) {
        int slot = jarSlot(player.getInventory());
        if (slot < 0) {
            return false;
        }
        Vec3 middle = creature.getBoundingBox().getCenter();
        ItemStack jar = CreatureJar.take(creature);
        player.getInventory().removeItem(slot, 1);
        if (player.getInventory().getItem(slot).isEmpty()) {
            player.getInventory().setItem(slot, jar); // a full bag in creative mode would swallow it
        } else if (!player.getInventory().add(jar)) {
            player.drop(jar, false);
        }
        sound(level, middle, LegacyIds.Sounds.CRAFTFAIL, 1f);
        FocusEffects.capture(level, middle);
        return true;
    }
}
