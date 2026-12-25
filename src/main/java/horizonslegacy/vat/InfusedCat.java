package horizonslegacy.vat;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;

/** A cat the vat made: tame from the start. One made of a stray belongs to whoever touches it first. */
abstract class InfusedCat extends Cat {
    /** The entity event that shows a tamed creature's hearts. */
    private static final byte HEARTS = 7;

    protected InfusedCat(EntityType<? extends InfusedCat> type, Level level) {
        super(type, level);
        setTame(true);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getOwnerUUID() != null) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide && !ForgeEventFactory.onAnimalTame(this, player)) {
            tame(player);
            level().broadcastEntityEvent(this, HEARTS);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
