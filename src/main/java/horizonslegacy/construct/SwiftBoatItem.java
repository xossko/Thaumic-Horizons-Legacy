package horizonslegacy.construct;

import java.util.function.Supplier;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A boat in the hand; it is set down as vanilla's are. */
public class SwiftBoatItem extends SteadyItem {
    private static final double REACH = 5;

    private final Supplier<? extends EntityType<? extends Boat>> boat;

    public SwiftBoatItem(Supplier<? extends EntityType<? extends Boat>> boat, Properties properties) {
        super(properties);
        this.boat = boat;
    }

    /** The boat at a place, not yet in the level. */
    Boat boatAt(Level level, Vec3 at, float heading) {
        Boat made = boat.get().create(level);
        made.moveTo(at.x, at.y, at.z, heading, 0f);
        return made;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        Vec3 eye = player.getEyePosition();
        boolean inTheWay = level.getEntities(player, player.getBoundingBox().expandTowards(player.getViewVector(1f).scale(REACH)).inflate(1),
                EntitySelector.NO_SPECTATORS.and(entity -> entity.isPickable() && entity.getBoundingBox().inflate(entity.getPickRadius()).contains(eye))).size() > 0;
        if (hit.getType() != HitResult.Type.BLOCK || inTheWay) {
            return InteractionResultHolder.pass(stack);
        }
        Boat made = boatAt(level, hit.getLocation(), player.getYRot());
        if (!level.noCollision(made, made.getBoundingBox())) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            level.addFreshEntity(made);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, hit.getLocation());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
