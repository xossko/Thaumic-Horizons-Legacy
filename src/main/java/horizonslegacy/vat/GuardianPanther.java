package horizonslegacy.vat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** A cat grown to a panther that fights for its tamer as a wolf does (Thaumic Horizons' EntityGuardianPanther). */
public class GuardianPanther extends InfusedCat implements InfusedCreature {
    private static final double HEALTH = 24;
    private static final double SPEED = 0.5;
    private static final double DAMAGE = 6;
    private static final ResourceLocation OCELOT = new ResourceLocation("textures/entity/cat/ocelot.png");
    /** Whether it wears an ocelot's coat; else the coat of the cat it was. */
    private static final EntityDataAccessor<Boolean> SPOTTED = SynchedEntityData.defineId(GuardianPanther.class, EntityDataSerializers.BOOLEAN);

    public GuardianPanther(EntityType<? extends GuardianPanther> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Cat.createAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, SPEED).add(Attributes.ATTACK_DAMAGE, DAMAGE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.5f));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1, 10f, 5f, false));
        goalSelector.addGoal(6, new BreedGoal(this, 0.8));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10f));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SPOTTED, true);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Spotted", entityData.get(SPOTTED));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SPOTTED, !tag.contains("Spotted") || tag.getBoolean("Spotted"));
    }

    @Override
    public void infusedFrom(LivingEntity former) {
        entityData.set(SPOTTED, !(former instanceof Cat));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE);
    }

    @Override
    public ResourceLocation getResourceLocation() {
        return entityData.get(SPOTTED) ? OCELOT : super.getResourceLocation();
    }

    /** Anybody may feed a hurt panther, and with anything. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        FoodProperties food = stack.getFoodProperties(this);
        if (food == null || getHealth() >= getMaxHealth()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide) {
            heal(food.getNutrition());
            playSound(SoundEvents.CAT_EAT, 1f, 1f);
            gameEvent(GameEvent.EAT, this);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
