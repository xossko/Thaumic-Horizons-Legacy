package horizonslegacy.vat;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RangedWrapper;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.essentia.EssentiaHolder;

/**
 * The seroconverter's contents and work: draws the essentia chosen on its screen and turns blood into an injection or a blast phial, once or
 * for as long as it has blood (Thaumic Horizons' TileBloodInfuser).
 */
public class SeroconverterBlockEntity extends BlockEntity implements EssentiaHolder, AspectContainer, MenuProvider {
    public static final int BLOOD = 0;
    public static final int OUTPUTS = 9;
    private static final int SUCTION = 128;

    /** How long it works. */
    public enum Mode {
        OFF, ONCE, ALWAYS
    }

    private AspectList chosen = new AspectList();
    private AspectList drawn = new AspectList();
    private Mode mode = Mode.OFF;
    private final ItemStackHandler items = new ItemStackHandler(1 + OUTPUTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == BLOOD && isBlood(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final LazyOptional<IItemHandler> hatch = LazyOptional.of(Hatch::new);

    public SeroconverterBlockEntity(BlockPos pos, BlockState state) {
        super(VatContent.SEROCONVERTER_ENTITY.get(), pos, state);
    }

    static boolean isBlood(ItemStack stack) {
        return stack.is(VatContent.BLOOD_SYRINGE.get()) || stack.is(VatContent.BLOOD_PHIAL.get());
    }

    public ItemStackHandler items() {
        return items;
    }

    public AspectList chosen() {
        return chosen;
    }

    public Mode mode() {
        return mode;
    }

    void setMode(Mode mode) {
        this.mode = mode;
        changed();
    }

    /** One unit more of an aspect, if there is room for it. */
    boolean choose(Aspect aspect) {
        if (chosen.total() >= BloodAlchemy.MOST) {
            return false;
        }
        chosen.add(aspect, 1);
        changed();
        return true;
    }

    /** One unit less of an aspect. */
    void drop(Aspect aspect) {
        if (chosen.remove(aspect, 1)) {
            changed();
        }
    }

    /** Whether there is blood in it, treated or not. */
    public boolean hasBlood() {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // ---- the work ----

    private int freeOutput() {
        for (int slot = 1; slot <= OUTPUTS; slot++) {
            if (items.getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /** The aspect it draws now, or null while it does not work or has all it needs. */
    @Nullable
    private Aspect lacking() {
        if (!works()) {
            return null;
        }
        for (Aspect aspect : chosen.aspects()) {
            if (drawn.get(aspect) < chosen.get(aspect)) {
                return aspect;
            }
        }
        return null;
    }

    private boolean works() {
        return mode != Mode.OFF && !chosen.isEmpty() && !items.getStackInSlot(BLOOD).isEmpty() && freeOutput() > 0;
    }

    static void tick(Level level, BlockPos pos, BlockState state, SeroconverterBlockEntity seroconverter) {
        seroconverter.work(level);
    }

    private void work(Level level) {
        if (!works()) {
            return;
        }
        Aspect lacking = lacking();
        if (lacking != null) {
            draw(level, lacking);
            return;
        }
        boolean phial = items.getStackInSlot(BLOOD).is(VatContent.BLOOD_PHIAL.get());
        ItemStack made = InjectionItem.of(phial, BloodAlchemy.effects(chosen), BloodAlchemy.colour(chosen));
        drawn = new AspectList();
        items.extractItem(BLOOD, 1, false);
        items.setStackInSlot(freeOutput(), made);
        if (mode == Mode.ONCE) {
            mode = Mode.OFF;
        }
        changed();
    }

    private void draw(Level level, Aspect aspect) {
        for (Direction direction : Direction.values()) {
            Direction side = direction.getOpposite();
            BlockPos next = worldPosition.relative(direction);
            if (direction != Direction.UP && level.isLoaded(next) && level.getBlockEntity(next) instanceof EssentiaHolder holder && holder.connects(side)
                    && holder.available(side) > 0 && holder.suction(side) < SUCTION && holder.minimumSuction() <= SUCTION
                    && holder.take(aspect, 1, side) > 0) {
                drawn.add(aspect, 1);
                changed();
                return;
            }
        }
    }

    // ---- essentia ----

    @Override
    public boolean connects(Direction side) {
        return side != Direction.UP;
    }

    @Override
    public int suction(Direction side) {
        return side != Direction.UP && lacking() != null ? SUCTION : 0;
    }

    @Nullable
    @Override
    public Aspect wanted(Direction side) {
        return side == Direction.UP ? null : lacking();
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
        int taken = side == Direction.UP || !works() ? 0 : Math.min(amount, chosen.get(aspect) - drawn.get(aspect));
        if (taken <= 0) {
            return 0;
        }
        drawn.add(aspect, taken);
        changed();
        return taken;
    }

    @Override
    public AspectList shownAspects() {
        return drawn;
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

    /** As a hopper finds it: blood goes in, only what was made of it comes out. */
    private final class Hatch extends RangedWrapper {
        private Hatch() {
            super(items, 0, 1 + OUTPUTS);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == BLOOD ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
        }
    }

    void spill() {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty() && level != null) {
                items.setStackInSlot(slot, ItemStack.EMPTY);
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.horizonslegacy.seroconverter");
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inventory, Player player) {
        return new SeroconverterMenu(window, inventory, this);
    }

    // ---- saving ----

    private void changed() {
        if (level != null) {
            setChanged();
            if (!level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putByte("mode", (byte) mode.ordinal());
        tag.put("chosen", chosen.save());
        tag.put("drawn", drawn.save());
        tag.put("items", items.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        mode = Mode.values()[Math.floorMod(tag.getByte("mode"), Mode.values().length)];
        chosen = AspectList.load(tag.getList("chosen", Tag.TAG_COMPOUND));
        drawn = AspectList.load(tag.getList("drawn", Tag.TAG_COMPOUND));
        if (tag.contains("items")) {
            items.deserializeNBT(tag.getCompound("items"));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
