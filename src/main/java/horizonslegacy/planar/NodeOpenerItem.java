package horizonslegacy.planar;

import horizonslegacy.core.Reequip;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.node.AuraNode;

/** A creative tool that tears a node open into a vortex that needs no attenuators (Thaumic Horizons' ItemNodeCheat). */
public class NodeOpenerItem extends Item {
    public NodeOpenerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        AuraNode node = ThaumicLegacyApi.nodes().at(level, pos);
        if (node == null || context.getPlayer() != null && !level.mayInteract(context.getPlayer(), pos)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            AspectList aspects = new AspectList();
            for (Aspect aspect : node.order()) {
                aspects.add(aspect, node.base(aspect));
            }
            level.setBlock(pos, PlanarContent.PLANAR_VORTEX.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof PlanarVortexBlockEntity vortex) {
                vortex.open(aspects, true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.horizonslegacy.node_opener.1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.horizonslegacy.node_opener.2").withStyle(ChatFormatting.GRAY));
    }

    /** Changes of its data do not make the hand put it away. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return Reequip.legacy(before, now, slotChanged);
    }
}
