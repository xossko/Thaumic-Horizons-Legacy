package horizonslegacy.construct;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.core.Effects;
import horizonslegacy.planar.FiniteLightningBolt;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * A block come alive (Thaumic Horizons' EntityGolemTH): it follows its owner, fights what is hostile and, when its time is up or it
 * falls, is a block again. A golem of the void has no block and no end, but does not stay obedient for ever.
 *
 * <p>{@link #animate} is the one way a block becomes a golem: the animation powder, the animation focus and the animus cloud call it.
 */
public class AnimatedGolem extends AbstractGolem implements OwnableEntity {
    /** Blocks that are no full cube and can still be animated. */
    public static final TagKey<Block> ANIMATABLE = TagKey.create(Registries.BLOCK, HorizonsLegacy.id("animatable"));
    /** Blocks that never can. */
    public static final TagKey<Block> NOT_ANIMATABLE = TagKey.create(Registries.BLOCK, HorizonsLegacy.id("not_animatable"));
    /** Blocks whose golems take half the harm of magic. */
    static final TagKey<Block> HALVES_MAGIC = TagKey.create(Registries.BLOCK, HorizonsLegacy.id("golem/halves_magic"));

    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(AnimatedGolem.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(AnimatedGolem.class, EntityDataSerializers.OPTIONAL_UUID);

    /** The entity event of a point of health back. */
    private static final byte HEAL = 5;
    private static final int GLOWS = 5;

    private static final int ENDLESS = -1;
    private static final int GUARD_RANGE = 16;
    private static final int OMENS = 3;

    private GolemKind kind = GolemKind.VOID;
    private boolean berserk;
    private boolean explosive;
    private int ticksLeft = ENDLESS;
    private int omens;
    private int regeneration;
    private boolean ended;

    private int glow;

    public AnimatedGolem(EntityType<? extends AnimatedGolem> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
        }
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE).add(Attributes.FOLLOW_RANGE, GUARD_RANGE);
    }

    // ---- making one ----

    /**
     * How a golem is made.
     *
     * @param ticks how long it lives without a golem core
     * @param berserk whether it attacks every creature but its owner and golems of its own block
     * @param explosive whether it ends in an explosion instead of its block
     */
    public record Making(int ticks, boolean berserk, boolean explosive) {
        /** The animation powder's: a minute, obedient, harmless. */
        public static final Making POWDER = new Making(1200, false, false);
    }

    /**
     * Whether the block there can become a golem: a full cube or one of the tag {@code animatable}, not of {@code not_animatable},
     * without a block entity (so nothing a block holds is ever lost or doubled), and one that magic may remove. Whether the player may
     * build there is asked by {@link #animate}. Both sides.
     */
    public static boolean animatable(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && (state.isSolidRender(level, pos) || state.is(ANIMATABLE)) && !state.is(NOT_ANIMATABLE)
                && ThaumicLegacyApi.wands().mayRemoveByMagic(level, pos, state);
    }

    /**
     * Turns the block into a golem. Refused, with nothing changed, when it is not {@link #animatable}, when the player may not build
     * there (adventure mode, spawn protection, a claim: the break event is fired) or when the payment fails.
     *
     * @param owner whom it follows and never harms; null for a masterless one, which nobody is asked for
     * @param payment called last, once everything else allows it: takes the price and says whether it was paid
     * @return the golem, already in the world, or null
     */
    @Nullable
    public static AnimatedGolem animate(ServerLevel level, BlockPos pos, @Nullable ServerPlayer owner, Making making, BooleanSupplier payment) {
        if (!animatable(level, pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (owner != null && !mayTake(level, pos, owner)) {
            return null;
        }
        // the event's listeners may have changed the block
        if (level.getBlockState(pos) != state || !payment.getAsBoolean()) {
            if (owner != null) {
                owner.connection.send(new ClientboundBlockUpdatePacket(level, pos));
            }
            return null;
        }
        AnimatedGolem golem = spawn(level, Vec3.atBottomCenterOf(pos), dry(state), owner == null ? null : owner.getUUID(), making);
        if (golem != null) {
            level.removeBlock(pos, false);
            level.gameEvent(owner, GameEvent.BLOCK_DESTROY, pos);
            BlockCrumbs.show(level, pos, state);
        }
        return golem;
    }

    /** A golem of the void: no block, no end, and one day no obedience. */
    @Nullable
    public static AnimatedGolem voidling(ServerLevel level, Vec3 at, @Nullable UUID owner) {
        return spawn(level, at, Blocks.AIR.defaultBlockState(), owner, new Making(ENDLESS, false, false));
    }

    private static boolean mayTake(ServerLevel level, BlockPos pos, ServerPlayer player) {
        return player.mayBuild() && level.mayInteract(player, pos)
                && ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) >= 0;
    }

    /** Null when something keeps it out of the world. */
    @Nullable
    private static AnimatedGolem spawn(ServerLevel level, Vec3 at, BlockState state, @Nullable UUID owner, Making making) {
        AnimatedGolem golem = new AnimatedGolem(ConstructContent.ANIMATED_GOLEM_ENTITY.get(), level);
        golem.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360f, 0f);
        golem.setYHeadRot(golem.getYRot());
        golem.setOwnerUUID(owner);
        golem.berserk = making.berserk();
        golem.explosive = making.explosive();
        golem.ticksLeft = making.ticks();
        golem.setBody(state);
        golem.setHealth(golem.getMaxHealth());
        if (!level.addFreshEntity(golem)) {
            return null;
        }
        level.playSound(null, at.x, at.y + 0.5, at.z, sound(LegacyIds.Sounds.WAND), SoundSource.PLAYERS, 1f, 1f);
        return golem;
    }

    /** The water a block stood in stays behind: a golem carries none away. */
    private static BlockState dry(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) ? state.setValue(BlockStateProperties.WATERLOGGED, false) : state;
    }

    // ---- what it is ----

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BLOCK, Blocks.AIR.defaultBlockState());
        entityData.define(OWNER, Optional.empty());
    }

    /** The block it was and will be; air for a golem of the void. */
    public BlockState body() {
        return entityData.get(BLOCK);
    }

    /** What it keeps of itself when it goes to work. */
    CompoundTag bodyData() {
        return GolemBodies.data(body(), berserk, explosive);
    }

    public GolemKind kind() {
        return kind;
    }

    public boolean berserk() {
        return berserk;
    }

    public boolean explosive() {
        return explosive;
    }

    /** Ticks it has left to live, or -1 when nothing ends it. */
    public int ticksLeft() {
        return ticksLeft;
    }

    @Override
    @Nullable
    public UUID getOwnerUUID() {
        return entityData.get(OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID owner) {
        entityData.set(OWNER, Optional.ofNullable(owner));
    }

    private void setBody(BlockState state) {
        entityData.set(BLOCK, state);
        kind = GolemKind.of(state);
        base(Attributes.MAX_HEALTH, kind.health);
        base(Attributes.ARMOR, kind.armour);
        base(Attributes.MOVEMENT_SPEED, kind.speed);
        base(Attributes.ATTACK_DAMAGE, 2 + kind.strength);
        base(ForgeMod.SWIM_SPEED.get(), kind.heavy() ? 2 : 1);
        setPathfindingMalus(BlockPathTypes.WATER, kind.heavy() ? 0f : BlockPathTypes.WATER.getMalus());
    }

    private void base(Attribute attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (BLOCK.equals(changed) && level().isClientSide) {
            kind = GolemKind.of(body());
        }
    }

    @Override
    protected Component getTypeName() {
        return name(body());
    }

    /** What a golem of that block is called. */
    static Component name(BlockState body) {
        return body.isAir() ? Component.translatable("entity.horizonslegacy.animated_golem.voidling")
                : Component.translatable("entity.horizonslegacy.animated_golem.of", body.getBlock().getName());
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(body().getBlock());
    }

    // ---- its mind ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new GolemGoals.ShunCreeper(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        goalSelector.addGoal(6, new GolemGoals.FollowOwner(this));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::isFoe));
    }

    /** Whom it attacks of its own accord. */
    public boolean isFoe(LivingEntity target) {
        if (target == this || target == getOwner() || !target.isAlive()) {
            return false;
        }
        if (berserk) {
            return (target instanceof Mob || target instanceof Player) && !(target instanceof AnimatedGolem other && other.body().is(body().getBlock()));
        }
        return target instanceof Enemy;
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        LivingEntity owner = getOwner();
        if (owner == null) {
            return super.isAlliedTo(other);
        }
        return other == owner || !berserk && (other instanceof AnimatedGolem golem && !golem.berserk && getOwnerUUID().equals(golem.getOwnerUUID())
                || owner.isAlliedTo(other));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ---- its life ----

    @Override
    public void aiStep() {
        super.aiStep();
        updateSwingTime();
        if (level() instanceof ServerLevel level) {
            if (isAlive() && !live(level)) {
                revert();
            }
        } else {
            glow = Math.max(0, glow - 1);
        }
    }

    /** One tick of its life; false when it was the last. */
    private boolean live(ServerLevel level) {
        if (--regeneration <= 0) {
            regeneration = kind.regeneration;
            if (getHealth() < getMaxHealth()) {
                heal(1f);
                level.broadcastEntityEvent(this, HEAL);
            }
        }
        if (ticksLeft == ENDLESS) {
            return kind != GolemKind.VOID || tickCount % 10 != 0 || random.nextInt(500) != 0 || !omen(level);
        }
        return --ticksLeft > 0;
    }

    /**
     * A golem of the void grows strange: three signs its owner is told of, wherever they are, then what it was waiting for. While the
     * owner is away it waits. True when it is no golem any more.
     */
    public boolean omen(ServerLevel level) {
        UUID owner = getOwnerUUID();
        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (owner != null && player == null) {
            return false;
        }
        if (omens < OMENS) {
            omens++;
            if (player != null) {
                player.sendSystemMessage(Component.translatable("message.horizonslegacy.golem_warning." + omens).withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_PURPLE));
            }
            return false;
        }
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(LegacyIds.Entities.ELDRITCH_GUARDIAN);
        if (type != null && type.create(level) instanceof Mob guardian) {
            guardian.moveTo(getX(), getY(), getZ(), getYRot(), 0f);
            guardian.restrictTo(blockPosition(), 32);
            guardian.setPersistenceRequired();
            Effects.burst(level, position().add(0, getBbHeight() / 2, 0), 2f);
            level.addFreshEntity(guardian);
        }
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            revert();
        }
    }

    /** Ends the golem at once: it explodes, or its block stands again where it stood. Server. */
    public void revert() {
        if (ended || isRemoved() || !(level() instanceof ServerLevel level)) {
            return;
        }
        ended = true;
        level.broadcastEntityEvent(this, (byte) 20);
        dropLeash(true, true);
        discard();
        GolemEnd.of(level, this, body(), explosive);
    }

    // ---- blows ----

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.CACTUS) || kind.fireResistant && source.is(DamageTypeTags.IS_FIRE) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        return super.hurt(source, level().isClientSide ? amount : GolemBodies.blow(this, body(), source, amount));
    }

    @Override
    public boolean fireImmune() {
        return kind.fireResistant || super.fireImmune();
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt bolt) {
        if (!(bolt instanceof FiniteLightningBolt)) {
            super.thunderHit(level, bolt);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        GolemBodies.struck(this, body(), target);
        return super.doHurtTarget(target);
    }

    // ---- players ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        InteractionResult employed = GolemBodies.employ(this, player, player.getItemInHand(hand));
        return employed.consumesAction() ? employed : super.mobInteract(player, hand);
    }

    /** A blow with a golem bell in either hand lets it go at once: a fighting mod may strike with the other hand and change the two for that moment. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof Player player && player.isHolding(held -> held.is(ConstructContent.GOLEM_BELLS))) {
            revert();
            return true;
        }
        return super.skipAttackInteraction(attacker);
    }

    // ---- client ----

    @Override
    public void handleEntityEvent(byte event) {
        if (event == HEAL) {
            glow = GLOWS;
        } else {
            super.handleEntityEvent(event);
        }
    }

    /** How strongly it glows of the health that has just come back, from 1 down to 0. */
    public float glow() {
        return (float) glow / GLOWS;
    }

    // ---- saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Block", NbtUtils.writeBlockState(body()));
        if (getOwnerUUID() != null) {
            tag.putUUID("Owner", getOwnerUUID());
        }
        tag.putInt("TicksLeft", ticksLeft);
        tag.putInt("Omens", omens);
        tag.putBoolean("Berserk", berserk);
        tag.putBoolean("Explosive", explosive);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // the body first: the saved health is cut to the greatest health it has when it is read
        setBody(NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Block")));
        super.readAdditionalSaveData(tag);
        setOwnerUUID(tag.hasUUID("Owner") ? tag.getUUID("Owner") : null);
        ticksLeft = tag.contains("TicksLeft") ? tag.getInt("TicksLeft") : ENDLESS;
        omens = Mth.clamp(tag.getInt("Omens"), 0, OMENS);
        berserk = tag.getBoolean("Berserk");
        explosive = tag.getBoolean("Explosive");
    }

    private static SoundEvent sound(ResourceLocation id) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
        return sound == null ? SoundEvents.EMPTY : sound;
    }
}
