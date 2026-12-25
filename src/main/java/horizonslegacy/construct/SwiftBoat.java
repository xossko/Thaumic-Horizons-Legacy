package horizonslegacy.construct;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A boat faster than vanilla's by a factor, that no fall breaks and that gives itself back as an item. */
abstract class SwiftBoat extends Boat {
    /** What a stroke of the paddles adds in vanilla, and what the water leaves of a boat's speed each tick. */
    private static final double STROKE = 0.04;
    private static final double GLIDE = 0.9;

    private final double extraStroke;
    private final Supplier<? extends Item> item;

    /** @param swiftness its top speed on water, 1 being vanilla's */
    SwiftBoat(EntityType<? extends SwiftBoat> type, Level level, double swiftness, Supplier<? extends Item> item) {
        super(type, level);
        this.extraStroke = STROKE * (swiftness - 1) / GLIDE;
        this.item = item;
    }

    /** The one who steers moves the boat, on their own client: the stronger stroke goes there too. */
    @Override
    public void tick() {
        if (level().isClientSide && isControlledByLocalInstance() && getPaddleState(PADDLE_LEFT) && getPaddleState(PADDLE_RIGHT)) {
            float heading = getYRot() * Mth.DEG_TO_RAD;
            setDeltaMovement(getDeltaMovement().add(-Mth.sin(heading) * extraStroke, 0, Mth.cos(heading) * extraStroke));
        }
        super.tick();
    }

    @Override
    protected void checkFallDamage(double fallen, boolean landed, BlockState state, BlockPos pos) {
        if (landed) {
            resetFallDistance();
        }
        super.checkFallDamage(fallen, landed, state, pos);
    }

    @Override
    public Item getDropItem() {
        return item.get();
    }
}
