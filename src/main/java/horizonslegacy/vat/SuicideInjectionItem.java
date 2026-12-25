package horizonslegacy.vat;

import horizonslegacy.HorizonsLegacy;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Kills its user, in creative mode too, to try out what death does (Thaumic Horizons' ItemSuicidePill). */
public class SuicideInjectionItem extends SteadyItem {
    private static final ResourceKey<DamageType> INJECTION = ResourceKey.create(Registries.DAMAGE_TYPE, HorizonsLegacy.id("suicide_injection"));
    private static final float DAMAGE = 1000f;

    public SuicideInjectionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(INJECTION)), DAMAGE);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.horizonslegacy.suicide_injection.1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.horizonslegacy.suicide_injection.2").withStyle(ChatFormatting.GRAY));
    }
}
