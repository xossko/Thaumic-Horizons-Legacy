package horizonslegacy.construct;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.ThaumicLegacyApi;

/** A working golem taken up with the bell: its block, and what it had of cores, upgrades and gear (Thaumic Horizons' ItemGolemPlacer). */
public class AnimatedGolemItem extends SteadyItem {
    /** The golem's own data, and what Thaumic Legacy keeps of it. */
    private static final String BODY = "body";
    private static final String GOLEM = "golem";

    public AnimatedGolemItem(Properties properties) {
        super(properties);
    }

    static ItemStack of(CompoundTag body, CompoundTag golem) {
        ItemStack stack = new ItemStack(ConstructContent.ANIMATED_GOLEM.get());
        stack.getOrCreateTag().put(BODY, body.copy());
        stack.getTag().put(GOLEM, golem);
        return stack;
    }

    /** The block of the golem in the stack; air for one of the void. */
    public static BlockState body(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return GolemBodies.body(tag == null ? new CompoundTag() : tag.getCompound(BODY));
    }

    /** Sets it down to work from the block clicked. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null || !player.mayUseItemAt(context.getClickedPos().relative(context.getClickedFace()), context.getClickedFace(), stack)) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        CompoundTag tag = stack.getOrCreateTag();
        PathfinderMob golem = ThaumicLegacyApi.golems().place(level, context.getClickedPos(), context.getClickedFace(), player,
                GolemBodies.id(GolemKind.of(body(stack))), tag.getCompound(BODY), ItemStack.EMPTY, tag.getCompound(GOLEM));
        if (golem == null) {
            return InteractionResult.FAIL;
        }
        if (stack.hasCustomHoverName()) {
            golem.setCustomName(stack.getHoverName());
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        BlockState body = body(stack);
        lines.add((body.isAir() ? Component.translatable("tooltip.horizonslegacy.animated_golem.voidling") : body.getBlock().getName())
                .withStyle(ChatFormatting.GRAY));
        if (stack.hasTag()) {
            ThaumicLegacyApi.golems().describe(stack.getTag().getCompound(GOLEM), lines);
        }
        super.appendHoverText(stack, level, lines, flag);
    }
}
