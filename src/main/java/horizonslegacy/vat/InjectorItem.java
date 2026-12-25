package horizonslegacy.vat;

import java.util.function.Consumer;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.network.NetworkHooks;
import thaumiclegacy.api.gear.RepairableGear;

/**
 * Shoots syringes and blast phials out of a drum of seven chambers. The drum turns by a chamber with every shot, and with a click when the
 * chamber before the bow is empty; sneaking opens it. (Thaumic Horizons' ItemInjector.)
 */
public class InjectorItem extends SteadyItem implements RepairableGear {
    public static final int CHAMBERS = 7;
    private static final String TURNS = "turns";
    private static final int DRAW = 30;
    private static final float LEAST_PULL = 0.1f;
    private static final float SPEED = 3f;
    private static final int FLAME = 100;

    public InjectorItem(Properties properties) {
        super(properties);
    }

    // ---- the drum ----

    /** What the chambers hold, the one before the bow first. Copies. */
    public static NonNullList<ItemStack> chambers(ItemStack injector) {
        NonNullList<ItemStack> chambers = NonNullList.withSize(CHAMBERS, ItemStack.EMPTY);
        if (injector.getTag() != null) {
            ContainerHelper.loadAllItems(injector.getTag(), chambers);
        }
        return chambers;
    }

    static void setChambers(ItemStack injector, NonNullList<ItemStack> chambers) {
        ContainerHelper.saveAllItems(injector.getOrCreateTag(), chambers);
    }

    /** The first chamber is empty now and goes to the back. */
    private static void turn(ItemStack injector) {
        NonNullList<ItemStack> chambers = chambers(injector);
        NonNullList<ItemStack> turned = NonNullList.withSize(CHAMBERS, ItemStack.EMPTY);
        for (int i = 1; i < CHAMBERS; i++) {
            turned.set(i - 1, chambers.get(i));
        }
        setChambers(injector, turned);
        CompoundTag tag = injector.getOrCreateTag();
        tag.putInt(TURNS, tag.getInt(TURNS) + 1);
    }

    /** Quarter turns the drum has made, for its look. */
    public static int turns(ItemStack injector) {
        return injector.getTag() == null ? 0 : injector.getTag().getInt(TURNS);
    }

    // ---- shooting ----

    /** How far the bow is drawn after so many ticks, from 0 to 1. */
    public static float pull(float ticks) {
        float part = ticks / DRAW;
        return Math.min(1f, (part * part + part * 2f) / 3f);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack injector = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer server) {
                int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
                NetworkHooks.openScreen(server, new SimpleMenuProvider((window, inventory, opener) -> new InjectorMenu(window, inventory, slot),
                        Component.translatable("container.horizonslegacy.injector")), buffer -> buffer.writeVarInt(slot));
            }
            return InteractionResultHolder.sidedSuccess(injector, level.isClientSide);
        }
        if (!chambers(injector).get(0).isEmpty()) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(injector);
        }
        if (!level.isClientSide) {
            turn(injector);
        }
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 1f, 1f);
        return InteractionResultHolder.consume(injector);
    }

    @Override
    public void releaseUsing(ItemStack injector, Level level, LivingEntity shooter, int left) {
        ItemStack load = chambers(injector).get(0);
        float pull = pull(getUseDuration(injector) - left);
        if (load.isEmpty() || pull < LEAST_PULL) {
            return;
        }
        if (!level.isClientSide) {
            level.addFreshEntity(load.is(VatContent.BLAST_PHIAL.get()) ? BlastPhialEntity.thrown(level, shooter, load, pull * SPEED)
                    : syringe(injector, level, shooter, load, pull));
            turn(injector);
            injector.hurtAndBreak(1, shooter, holder -> {
                holder.broadcastBreakEvent(holder.getUsedItemHand());
                chambers(injector).forEach(holder::spawnAtLocation);
            });
        }
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.ARROW_SHOOT, shooter.getSoundSource(), 1f,
                1f / (level.random.nextFloat() * 0.4f + 1.2f) + pull * 0.5f);
        if (shooter instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
    }

    private static SyringeEntity syringe(ItemStack injector, Level level, LivingEntity shooter, ItemStack load, float pull) {
        SyringeEntity syringe = new SyringeEntity(level, shooter, load);
        syringe.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0f, pull * SPEED, 1f);
        syringe.setCritArrow(pull >= 1f);
        int power = injector.getEnchantmentLevel(Enchantments.POWER_ARROWS);
        if (power > 0) {
            syringe.setBaseDamage(syringe.getBaseDamage() + power * 0.5 + 0.5);
        }
        syringe.setKnockback(injector.getEnchantmentLevel(Enchantments.PUNCH_ARROWS));
        if (injector.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0) {
            syringe.setSecondsOnFire(FLAME);
        }
        syringe.pickup = shooter instanceof Player ? AbstractArrow.Pickup.ALLOWED : AbstractArrow.Pickup.DISALLOWED;
        return syringe;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    /** The bow is a part of its model that draws itself; the arms only hold it. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    // ---- enchanting ----

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 3;
    }

    /** What a bow takes, but not infinity: a syringe is never without its blood. */
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return super.canApplyAtEnchantingTable(stack, enchantment) || enchantment.category == EnchantmentCategory.BOW && enchantment != Enchantments.INFINITY_ARROWS;
    }

    @Override
    public boolean canContinueUsing(ItemStack before, ItemStack after) {
        return before.is(after.getItem());
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        horizonslegacy.vat.client.VatItemLooks.injector(consumer);
    }
}
