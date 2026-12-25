package horizonslegacy.soul;

import horizonslegacy.vat.VatSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import thaumiclegacy.api.LegacyIds;

/** The inspiratron's contents and work: a brain that writes down what souls remember (Thaumic Horizons' TileInspiratron). */
public class InspiratronBlockEntity extends BlockEntity implements SoulReceiver, MenuProvider {
    public static final int PAPER = 0;
    public static final int KNOWLEDGE = 1;
    /** Lines on a full page. */
    public static final int PAGE = 100;
    /** How often a scrap of a soul is worth a line. */
    private static final float INSPIRATION = 0.03f;
    /** How far the brain sees a player, and which part of the way to them it turns in a tick. */
    private static final double SIGHT = 6;
    private static final float TURN = 0.04f;

    private final ItemStackHandler slots = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == PAPER && stack.is(Items.PAPER);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> hatch = LazyOptional.of(() -> new Hatch(slots, 1));
    private int lines;
    // on a client: which way the brain looks, in radians
    private float gaze;
    private float lastGaze;
    private float idle;

    public InspiratronBlockEntity(BlockPos pos, BlockState state) {
        super(SoulContent.INSPIRATRON_ENTITY.get(), pos, state);
    }

    public IItemHandler items() {
        return slots;
    }

    /** Lines on the page it writes, of {@link #PAGE}. */
    public int lines() {
        return lines;
    }

    // ---- work ----

    @Override
    public boolean takesSouls() {
        ItemStack written = slots.getStackInSlot(KNOWLEDGE);
        return !slots.getStackInSlot(PAPER).isEmpty() && written.getCount() < knowledge().getMaxStackSize();
    }

    @Override
    public void takeSouls(ServerLevel level, int scraps) {
        for (int i = 0; i < scraps; i++) {
            if (level.random.nextFloat() < INSPIRATION) {
                lines++;
                VatSounds.play(level, worldPosition, LegacyIds.Sounds.WRITE, SoundSource.BLOCKS, 0.2f, level.random.nextFloat());
            }
        }
        if (lines >= PAGE) {
            lines -= PAGE;
            slots.extractItem(PAPER, 1, false);
            ItemStack written = slots.getStackInSlot(KNOWLEDGE);
            slots.setStackInSlot(KNOWLEDGE, written.isEmpty() ? knowledge() : written.copyWithCount(written.getCount() + 1));
        }
        setChanged();
    }

    private static ItemStack knowledge() {
        return new ItemStack(BuiltInRegistries.ITEM.get(LegacyIds.Items.KNOWLEDGE_FRAGMENT));
    }

    /** What it holds falls out as it is broken. */
    void spill(Level level) {
        for (int slot = 0; slot < slots.getSlots(); slot++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), slots.getStackInSlot(slot));
            slots.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    // ---- to the eye ----

    /** On a client: the brain turns to the player closest to it, and slowly round when there is none. */
    static void look(Level level, BlockPos pos, BlockState state, InspiratronBlockEntity inspiratron) {
        Player near = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SIGHT, false);
        inspiratron.idle = near == null ? inspiratron.idle + 0.01f : (float) Mth.atan2(near.getX() - pos.getX() - 0.5, near.getZ() - pos.getZ() - 0.5);
        inspiratron.lastGaze = inspiratron.gaze;
        float way = (float) Math.IEEEremainder(inspiratron.idle - inspiratron.gaze, Mth.TWO_PI);
        inspiratron.gaze += way * TURN;
    }

    /** Which way the brain looks, in radians from the south to the east. */
    public float gaze(float partialTick) {
        return Mth.lerp(partialTick, lastGaze, gaze);
    }

    // ---- window ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.horizonslegacy.inspiratron");
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inventory, Player player) {
        return new InspiratronMenu(window, inventory, this, new DataSlot() {
            @Override
            public int get() {
                return lines;
            }

            @Override
            public void set(int value) {
            }
        });
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ITEM_HANDLER ? hatch.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        hatch.invalidate();
    }

    // ---- data ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", slots.serializeNBT());
        tag.putInt("Lines", lines);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Items")) {
            slots.deserializeNBT(tag.getCompound("Items"));
        }
        lines = Mth.clamp(tag.getInt("Lines"), 0, PAGE);
    }
}
