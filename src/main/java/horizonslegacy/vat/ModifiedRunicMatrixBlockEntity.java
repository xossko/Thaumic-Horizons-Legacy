package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.wand.WandTarget;

/** A wand on the matrix starts the infusion of the vat below it (Thaumic Horizons' TileVatMatrix). */
public class ModifiedRunicMatrixBlockEntity extends BlockEntity implements WandTarget, AspectContainer {
    public ModifiedRunicMatrixBlockEntity(BlockPos pos, BlockState state) {
        super(VatContent.MODIFIED_RUNIC_MATRIX_ENTITY.get(), pos, state);
    }

    /** The vat it stands on. */
    @Nullable
    public VatBlockEntity vat() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof VatBlockEntity vat ? vat : null;
    }

    @Override
    public InteractionResult onWand(UseOnContext context) {
        VatBlockEntity vat = vat();
        if (vat == null || context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            VatInfusion.start(server, vat, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public AspectList shownAspects() {
        VatBlockEntity vat = vat();
        return vat == null ? new AspectList() : vat.shownAspects();
    }

    /** Its cubes and its rays reach beyond the block. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(2);
    }
}
