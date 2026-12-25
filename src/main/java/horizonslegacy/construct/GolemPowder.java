package horizonslegacy.construct;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** Golem animation powder: a pinch on a block makes a golem of it for a minute (Thaumic Horizons' ItemGolemPowder). */
public class GolemPowder extends SteadyItem {
    public GolemPowder(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (context.getPlayer() == null || !context.getPlayer().mayUseItemAt(context.getClickedPos(), context.getClickedFace(), stack)
                || !AnimatedGolem.animatable(context.getLevel(), context.getClickedPos())) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
            AnimatedGolem golem = AnimatedGolem.animate(level, context.getClickedPos(), player, AnimatedGolem.Making.POWDER, () -> {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                return true;
            });
            return golem == null ? InteractionResult.FAIL : InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }
}
