package horizonslegacy.vat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.items.IItemHandlerModifiable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.gear.VisStorageGear;
import top.theillusivec4.curios.api.CuriosApi;

/** Vis that creatures give to the people round them. */
final class VisGift {
    private static final double REACH = 5;

    private VisGift() {
    }

    /** Fills the wands in the hands and the vis amulets round the necks near by: so many centivis of each primal. */
    static void toPeopleRound(LivingEntity giver, int centivis) {
        for (Player player : giver.level().getEntitiesOfClass(Player.class, new AABB(giver.position(), giver.position()).inflate(REACH), Player::isAlive)) {
            if (!player.isSpectator()) {
                give(player, centivis);
            }
        }
    }

    private static void give(Player player, int centivis) {
        ItemStack held = player.getMainHandItem();
        if (ThaumicLegacyApi.wands().isWand(held)) {
            for (Aspect primal : Aspects.primals()) {
                ThaumicLegacyApi.wands().addVis(held, primal, centivis);
            }
        }
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            IItemHandlerModifiable worn = curios.getEquippedCurios();
            for (int slot = 0; slot < worn.getSlots(); slot++) {
                fill(worn.getStackInSlot(slot), centivis);
            }
        });
    }

    private static void fill(ItemStack stack, int centivis) {
        if (stack.getItem() instanceof VisStorageGear gear) {
            int capacity = gear.visCapacity(stack);
            for (Aspect primal : Aspects.primals()) {
                int stored = gear.storedVis(stack, primal);
                if (stored < capacity) {
                    gear.setStoredVis(stack, primal, Math.min(capacity, stored + centivis));
                }
            }
        }
    }
}
