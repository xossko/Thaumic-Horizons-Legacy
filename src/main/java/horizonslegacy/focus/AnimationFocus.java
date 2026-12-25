package horizonslegacy.focus;

import horizonslegacy.construct.AnimatedGolem;
import horizonslegacy.construct.GolemKind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.FocusBase;
import thaumiclegacy.api.wand.FocusUpgrade;

/** The focus that makes a golem of a block (Thaumic Horizons' ItemFocusAnimation). */
public class AnimationFocus extends FocusBase {
    private static final int LIFE = 600;
    private static final int LONGER = 200;

    public AnimationFocus(Properties properties) {
        super(properties, 0xE5B700, price(1000), false);
    }

    /** So much of each primal. The dearest kinds of golem cost 1250, the cheapest 500; the tooltip shows a stone one's 1000. */
    private static AspectList price(int centivis) {
        AspectList price = new AspectList();
        for (Aspect primal : Aspects.primals()) {
            price.add(primal, centivis);
        }
        return price;
    }

    @Override
    public ResourceLocation ornamentSprite() {
        return LegacyTextures.FOCUS_WHATEVER_ORN_SPRITE;
    }

    @Override
    public List<FocusUpgrade> upgradesAt(ItemStack focus, int rank) {
        return List.of(FocusUpgrade.FRUGAL, FocusUpgrade.EXTEND);
    }

    @Override
    public boolean cast(Level level, Player player, ItemStack wand, ItemStack focus, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        BlockPos pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !AnimatedGolem.animatable(level, pos)) {
            return false;
        }
        AspectList price = price(GolemKind.of(level.getBlockState(pos)).vis);
        if (!ThaumicLegacyApi.wands().spend(wand, player, price, false, true)) {
            return false;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer owner)) {
            return true;
        }
        AnimatedGolem.Making making = new AnimatedGolem.Making(LIFE + LONGER * ThaumicLegacyApi.wands().focusLevel(wand, FocusUpgrade.EXTEND),
                FocusUpgrades.rank(focus, FocusUpgrades.BERSERK) > 0, FocusUpgrades.rank(focus, FocusUpgrades.DETONATION) > 0);
        return AnimatedGolem.animate(server, pos, owner, making, () -> ThaumicLegacyApi.wands().spend(wand, player, price, false, false)) != null;
    }
}
