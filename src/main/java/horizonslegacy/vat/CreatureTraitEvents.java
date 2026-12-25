package horizonslegacy.vat;

import horizonslegacy.core.Effects;
import horizonslegacy.focus.FocusEffects;
import horizonslegacy.recipe.CreatureTrait;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;

/** What the infusions of a creature do. (From Thaumic Horizons' EventHandlerEntity.) */
public final class CreatureTraitEvents {
    private static final int SHOCK_PAUSE = 30;
    private static final int CHARGE_PAUSE = 100;
    private static final int VENOM = 40;

    private CreatureTraitEvents() {
    }

    /** Holds an endless effect on a living being, without swirls and beyond the reach of milk; a stronger one it has hides it for its time. */
    static void keep(LivingEntity living, MobEffect effect) {
        MobEffectInstance there = living.getEffect(effect);
        if (there == null) {
            MobEffectInstance endless = new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, true, false, false);
            endless.setCurativeItems(java.util.List.of());
            living.addEffect(endless);
        }
    }

    /** Takes such an endless effect away again; one from a potion stays. */
    static void letGo(LivingEntity living, MobEffect effect) {
        MobEffectInstance there = living.getEffect(effect);
        if (there != null && there.isInfiniteDuration() && there.isAmbient() && !there.isVisible()) {
            living.removeEffect(effect);
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity creature = event.getEntity();
        if (creature instanceof Player || !creature.isAlive()) {
            return;
        }
        CreatureInfusions infusions = CreatureInfusions.of(creature);
        if (infusions == null || infusions.traits().isEmpty()) {
            return;
        }
        if (creature.level().isClientSide) {
            if (infusions.has(CreatureTrait.DIAMONDFLESH) && creature.getRandom().nextInt(4) == 0) {
                Vec3 at = new Vec3(creature.getRandomX(0.6), creature.getRandomY(), creature.getRandomZ(0.6));
                int colour = ThaumicLegacyApi.effects().colourOfType(7, false, creature.getRandom());
                ThaumicLegacyApi.effects().sparkle(creature.level(), at, colour, 2f, 12, 0f);
            }
            return;
        }
        if (creature.tickCount % 20 == 1) {
            if (infusions.has(CreatureTrait.QUICKSILVER_LIMBS)) {
                keep(creature, MobEffects.JUMP);
            }
            if (infusions.has(CreatureTrait.AWAKENED_BLOOD)) {
                keep(creature, MobEffects.REGENERATION);
            }
            if (infusions.has(CreatureTrait.DIAMONDFLESH)) {
                keep(creature, MobEffects.DAMAGE_RESISTANCE);
            }
        }
        if (infusions.has(CreatureTrait.SHOCK_SKIN) && creature.tickCount % SHOCK_PAUSE == 0) {
            shock(creature);
        }
        if (infusions.has(CreatureTrait.RUNIC_HIDE) && creature.tickCount % CHARGE_PAUSE == 0) {
            infusions.setCharge(infusions.charge() + 1);
        }
    }

    private static void shock(LivingEntity creature) {
        LivingEntity target = creature.getLastHurtByMob() == null && creature instanceof Mob mob ? mob.getTarget() : creature.getLastHurtByMob();
        if (target != null && target.isAlive() && target.level() == creature.level() && creature.distanceToSqr(target) < 32 * 32) {
            target.hurt(creature.damageSources().indirectMagic(creature, creature), 1f);
            arc(creature, target);
        }
    }

    /** A thin blue spark from the middle of one living being to that of another. */
    static void arc(LivingEntity from, LivingEntity to) {
        Effects.arc(from.level(), from.position().add(0, from.getBbHeight() / 2, 0), to.position().add(0, to.getBbHeight() / 2, 0), 0.2f, 0.8f, 0.8f, 1f);
        VatSounds.play(from, LegacyIds.Sounds.ZAP, 1f, 1f + (from.getRandom().nextFloat() - from.getRandom().nextFloat()) * 0.2f);
    }

    /** An enderheart is gone before the shot arrives. */
    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        LivingEntity creature = event.getEntity();
        if (creature.level() instanceof ServerLevel level && creature.isAlive() && event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                && CreatureInfusions.has(creature, CreatureTrait.ENDERHEART)) {
            event.setCanceled(true);
            blink(level, creature);
        }
    }

    private static void blink(ServerLevel level, LivingEntity creature) {
        double x = creature.getX() + (creature.getRandom().nextDouble() - 0.5) * 64;
        double y = creature.getY() + (creature.getRandom().nextInt(64) - 32);
        double z = creature.getZ() + (creature.getRandom().nextDouble() - 0.5) * 64;
        var asked = new net.minecraftforge.event.entity.EntityTeleportEvent.EnderEntity(creature, x, y, z);
        if (net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(asked)) {
            return;
        }
        Vec3 from = creature.position();
        // vanilla's own search: down to the first floor, not into a wall or a liquid
        if (!creature.randomTeleport(asked.getTargetX(), asked.getTargetY(), asked.getTargetZ(), true)) {
            return;
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, creature.getSoundSource(), 1f, 1f);
        creature.playSound(SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        if (event.getSource().getDirectEntity() instanceof LivingEntity biter && biter != victim && event.getAmount() > 0
                && CreatureInfusions.has(biter, CreatureTrait.ELDRITCH_FANGS)) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM), biter);
        }
    }

    /** The runic hide takes the blow, last of all, when armour and other mods have had their say. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void absorb(LivingHurtEvent event) {
        LivingEntity creature = event.getEntity();
        if (creature.level().isClientSide || !CreatureInfusions.has(creature, CreatureTrait.RUNIC_HIDE)) {
            return;
        }
        CreatureInfusions infusions = CreatureInfusions.of(creature);
        DamageSource source = event.getSource();
        if (infusions.charge() <= 0 || event.getAmount() <= 0 || source.is(DamageTypes.DROWN) || source.is(DamageTypes.WITHER) || source.is(DamageTypes.STARVE)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        ThaumicLegacyApi.effects().shieldRipple(creature, source);
        float amount = event.getAmount();
        if (infusions.charge() > amount) {
            infusions.setCharge(infusions.charge() - Math.max(1, (int) amount));
            event.setAmount(0f);
        } else {
            event.setAmount(amount - infusions.charge());
            infusions.setCharge(0);
        }
    }

    /** A wand puts a portable creature into a jar; its owner's hand tells a loyal one to wait or to come. */
    @SubscribeEvent
    public static void clicked(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof LivingEntity creature) || creature instanceof Player || !creature.isAlive()) {
            return;
        }
        CreatureInfusions infusions = CreatureInfusions.of(creature);
        if (infusions == null) {
            return;
        }
        Player player = event.getEntity();
        InteractionResult answer = null;
        if (infusions.has(CreatureTrait.PORTABILITY) && ThaumicLegacyApi.wands().isWand(event.getItemStack())) {
            answer = InteractionResult.sidedSuccess(player.level().isClientSide);
            if (player.level() instanceof ServerLevel level) {
                jar(level, creature);
            }
        } else if (infusions.has(CreatureTrait.INSTILLED_LOYALTY) && event.getHand() == InteractionHand.MAIN_HAND && !player.level().isClientSide
                && player.getUUID().equals(infusions.owner()) && !isFed(creature, player)) {
            infusions.setWaiting(!infusions.isWaiting());
            if (creature instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            player.displayClientMessage(Component.translatable(infusions.isWaiting() ? "message.horizonslegacy.creature_waits"
                    : "message.horizonslegacy.creature_follows", creature.getDisplayName())
                    .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY), false);
            if (creature instanceof TamableAnimal pet && pet.isTame()) {
                // it would take the click for its own order to sit; others are still ridden, shorn and milked
                answer = InteractionResult.SUCCESS;
            }
        }
        if (answer != null) {
            event.setCancellationResult(answer);
            event.setCanceled(true);
        }
    }

    /** Food, a lead, a name or a dye is still given to it. */
    private static boolean isFed(LivingEntity creature, Player player) {
        var held = player.getMainHandItem();
        return creature instanceof net.minecraft.world.entity.animal.Animal animal && animal.isFood(held) || held.isEdible() || held.is(net.minecraft.world.item.Items.LEAD)
                || held.is(net.minecraft.world.item.Items.NAME_TAG) || held.is(Tags.Items.DYES);
    }

    private static void jar(ServerLevel level, LivingEntity creature) {
        Vec3 middle = creature.position().add(0, creature.getBbHeight() / 2, 0);
        creature.spawnAtLocation(CreatureJar.take(creature), 1f);
        FocusEffects.capture(level, middle);
    }
}
