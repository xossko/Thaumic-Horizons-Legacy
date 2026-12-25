package horizonslegacy.vat;

import java.util.Comparator;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/**
 * Walks to cobblestone that lies about and eats it, one stone at a time (Thaumic Horizons' EntityAIEatStone). Like the taintfeeder's
 * goal it claims neither the legs nor the eyes: strolling and looking about do not keep a boar from its food.
 */
final class EatCobblestoneGoal extends Goal {
    private static final double SIGHT = 16;
    private static final double BITE = 2;
    private static final double SPEED = 1.25;
    private static final int PATIENCE = 500;
    private final OreBoar boar;
    @Nullable
    private ItemEntity stone;
    private boolean fed;
    private long hungryAt;
    private int ticksLeft;

    EatCobblestoneGoal(OreBoar boar) {
        this.boar = boar;
    }

    private static boolean edible(ItemEntity item) {
        return item.isAlive() && !item.hasPickUpDelay() && item.getItem().is(Tags.Items.COBBLESTONE);
    }

    @Override
    public boolean canUse() {
        if (boar.level().getGameTime() < hungryAt) {
            return false;
        }
        stone = boar.level().getEntitiesOfClass(ItemEntity.class, boar.getBoundingBox().inflate(SIGHT),
                item -> edible(item) && item.distanceToSqr(boar) < SIGHT * SIGHT).stream().min(Comparator.comparingDouble(boar::distanceToSqr)).orElse(null);
        return stone != null;
    }

    @Override
    public void start() {
        ticksLeft = adjustedTickDelay(PATIENCE);
        fed = false;
        boar.getNavigation().moveTo(stone, SPEED);
        tick();
    }

    @Override
    public boolean canContinueToUse() {
        return ticksLeft > 0 && stone != null && edible(stone) && !boar.getNavigation().isDone();
    }

    @Override
    public void tick() {
        ticksLeft--;
        if (stone == null || !edible(stone)) {
            return;
        }
        boar.getLookControl().setLookAt(stone, 30f, 30f);
        if (boar.distanceToSqr(stone) <= BITE) {
            fed = true;
            boar.digest();
            boar.take(stone, 1);
            boar.level().playSound(null, stone, SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.2f,
                    ((boar.getRandom().nextFloat() - boar.getRandom().nextFloat()) * 0.7f + 1f) * 2f);
            ItemStack left = stone.getItem().copy();
            left.shrink(1);
            stone.setItem(left);
            if (left.isEmpty()) {
                stone.discard();
            }
        }
    }

    @Override
    public void stop() {
        if (!fed && stone != null && edible(stone)) { // out of its reach
            hungryAt = boar.level().getGameTime() + EatTaintGoal.REST_AFTER_NOTHING;
        }
        stone = null;
        boar.getNavigation().stop();
    }
}
