package horizonslegacy.vat;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.essentia.EssentiaHolder;

/** The middle of a side of a vat's base: takes in essentia, samples and nutrients (Thaumic Horizons' TileVatConnector). */
public class VatConnectorBlockEntity extends VatPartBlockEntity implements EssentiaHolder {
    /** Pull on the tubes while the vat wants anything. */
    static final int SUCTION = 128;

    private final LazyOptional<IItemHandler> hatch = LazyOptional.of(Hatch::new);

    public VatConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(VatContent.VAT_CONNECTOR.get(), pos, state);
    }

    // ---- essentia ----

    @Override
    public boolean connects(Direction side) {
        return true;
    }

    @Override
    public int suction(Direction side) {
        VatBlockEntity vat = vat();
        return vat != null && !vat.demanded().isEmpty() ? SUCTION : 0;
    }

    @Nullable
    @Override
    public Aspect wanted(Direction side) {
        VatBlockEntity vat = vat();
        return vat == null ? null : vat.wanted();
    }

    @Override
    public int minimumSuction() {
        return 0;
    }

    @Nullable
    @Override
    public Aspect offered(Direction side) {
        return null;
    }

    @Override
    public int available(Direction side) {
        return 0;
    }

    @Override
    public int take(Aspect aspect, int amount, Direction side) {
        return 0;
    }

    @Override
    public int add(Aspect aspect, int amount, Direction side) {
        VatBlockEntity vat = vat();
        return vat == null ? 0 : vat.takeIn(aspect, amount);
    }

    // ---- items ----

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ITEM_HANDLER ? hatch.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        hatch.invalidate();
    }

    /** The vat's two places as a hopper finds them: things go in, nothing comes out. */
    private final class Hatch implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            VatBlockEntity vat = vat();
            return vat == null ? ItemStack.EMPTY : vat.items().getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            VatBlockEntity vat = vat();
            return vat == null ? stack : vat.items().insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            VatBlockEntity vat = vat();
            return vat != null && vat.items().isItemValid(slot, stack);
        }
    }
}
