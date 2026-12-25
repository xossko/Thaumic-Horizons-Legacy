package horizonslegacy.vat;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** A chicken that leaves other things behind than eggs, each in its own time. */
abstract class LayingChicken extends Chicken {
    /** One thing it leaves behind: the name its time is saved under, what it is, and the ticks between two of them from least to below least + spread. */
    protected record Clutch(String key, Supplier<? extends Item> item, int least, int spread) {
    }

    private final List<Clutch> clutches;
    private final int[] ticksLeft;

    protected LayingChicken(EntityType<? extends LayingChicken> type, Level level, List<Clutch> clutches) {
        super(type, level);
        this.clutches = clutches;
        this.ticksLeft = new int[clutches.size()];
        for (int i = 0; i < ticksLeft.length; i++) {
            ticksLeft[i] = nextTime(clutches.get(i));
        }
    }

    private int nextTime(Clutch clutch) {
        return clutch.least() + random.nextInt(clutch.spread());
    }

    @Override
    public void aiStep() {
        eggTime = Integer.MAX_VALUE; // it lays no ordinary eggs
        super.aiStep();
        if (level().isClientSide || !isAlive() || isBaby() || isChickenJockey()) {
            return;
        }
        for (int i = 0; i < ticksLeft.length; i++) {
            if (--ticksLeft[i] <= 0) {
                Clutch clutch = clutches.get(i);
                playSound(SoundEvents.CHICKEN_EGG, 1f, (random.nextFloat() - random.nextFloat()) * 0.2f + 1f);
                spawnAtLocation(clutch.item().get());
                gameEvent(GameEvent.ENTITY_PLACE);
                ticksLeft[i] = nextTime(clutch);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.remove("EggLayTime");
        for (int i = 0; i < ticksLeft.length; i++) {
            tag.putInt(clutches.get(i).key(), ticksLeft[i]);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (int i = 0; i < ticksLeft.length; i++) {
            if (tag.contains(clutches.get(i).key())) {
                ticksLeft[i] = tag.getInt(clutches.get(i).key());
            }
        }
    }
}
