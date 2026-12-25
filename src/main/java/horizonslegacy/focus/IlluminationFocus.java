package horizonslegacy.focus;

import horizonslegacy.core.TabStacks;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.FocusBase;
import thaumiclegacy.api.wand.FocusUpgrade;

/** The focus that hangs orbs of light in the air, in the colour it was dyed (Thaumic Horizons' ItemFocusIllumination). */
public class IlluminationFocus extends FocusBase implements TabStacks {
    /** The stack's key for its colour: the dye's name. Glowstone's yellow without it. */
    public static final String COLOR = "Color";

    public IlluminationFocus(Properties properties) {
        super(properties, 0xDECF2A, new AspectList().add(Aspects.get("ignis"), 100).add(Aspects.get("aer"), 100), false);
    }

    public static DyeColor dye(ItemStack focus) {
        return focus.getTag() == null ? DyeColor.YELLOW : DyeColor.byName(focus.getTag().getString(COLOR), DyeColor.YELLOW);
    }

    public static ItemStack withDye(ItemStack focus, DyeColor dye) {
        if (dye == DyeColor.YELLOW) {
            focus.removeTagKey(COLOR);
        } else {
            focus.getOrCreateTag().putString(COLOR, dye.getName());
        }
        return focus;
    }

    /** The colour of its orbs: that of the dye's fireworks. */
    public static int light(DyeColor dye) {
        return dye.getFireworkColor();
    }

    /** The gem on the wand shines in the colour of its orbs. */
    @Override
    public int colour(ItemStack focus) {
        return light(dye(focus));
    }

    @Override
    public List<FocusUpgrade> upgradesAt(ItemStack focus, int rank) {
        return List.of(FocusUpgrade.FRUGAL);
    }

    /** An orb in the air before the face looked at. */
    @Override
    public boolean cast(Level level, Player player, ItemStack wand, ItemStack focus, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        if (hit.getType() != HitResult.Type.BLOCK || !level.isInWorldBounds(pos) || !level.getBlockState(pos).isAir()
                || !player.mayUseItemAt(pos, hit.getDirection(), wand) || !level.mayInteract(player, pos) || !canPay(wand, focus, player)) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }
        Block orb = FocusUpgrades.rank(focus, FocusUpgrades.SOLAR) > 0 ? FocusContent.SOLAR_LIGHT_ORB.get() : FocusContent.LIGHT_ORB.get();
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlockAndUpdate(pos, orb.defaultBlockState().setValue(LightOrbBlock.COLOR, dye(focus)));
        if (ForgeEventFactory.onBlockPlace(player, before, hit.getDirection()) || !pay(level, wand, focus, player)) {
            before.restore(true, false);
            return false;
        }
        BeamFocus.sound(level, Vec3.atCenterOf(pos), LegacyIds.Sounds.WAND, 1f);
        return true;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId() + "." + dye(stack).getName();
    }

    @Override
    public String swapIdentity(ItemStack focus) {
        return dye(focus).getName();
    }

    /** All sixteen, from black to white. */
    @Override
    public void addTabStacks(Consumer<ItemStack> tab) {
        for (int i = 15; i >= 0; i--) {
            tab.accept(withDye(new ItemStack(this), DyeColor.byId(i)));
        }
    }
}
