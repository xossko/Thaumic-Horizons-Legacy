package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;

/** A block of a formed vat: shows the essentia of its vat (Thaumic Horizons' TileVatSlave). */
public class VatPartBlockEntity extends BlockEntity implements AspectContainer {
    public VatPartBlockEntity(BlockPos pos, BlockState state) {
        this(VatContent.VAT_PART.get(), pos, state);
    }

    protected VatPartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The vat this block is part of, or null while it is formed or broken. */
    @Nullable
    public VatBlockEntity vat() {
        return VatShape.vatOf(level, worldPosition, getBlockState());
    }

    @Override
    public AspectList shownAspects() {
        VatBlockEntity vat = vat();
        return vat == null ? new AspectList() : vat.shownAspects();
    }
}
