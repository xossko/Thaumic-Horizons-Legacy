package horizonslegacy.soul;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspects;

/**
 * The soul sieve's sand and its work: shakes the souls out of soul sand for the machine or the brain in a jar above it and lets the clean
 * sand fall below. It rests while nobody takes the souls (Thaumic Horizons' TileSoulExtractor).
 */
public class SoulSieveBlockEntity extends SyncedBlockEntity implements MenuProvider {
    /** Scraps of souls in a block of soul sand; the sieve frees one a tick by itself. */
    public static final int SCRAPS = 1200;
    /** The most centivis of aer it draws in a tick; each frees one scrap more. */
    private static final int MOST_VIS = 10;
    /** How often a scrap is worth a point of experience to a brain. */
    private static final float WISDOM = 0.01f;
    /** Ticks of one shake to and fro, and how far the grid goes down. */
    public static final int SHAKE = 360;
    private static final float DEPTH = 0.3125f;

    private final ItemStackHandler sand = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.SOUL_SAND);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> hatch = LazyOptional.of(() -> new Hatch(sand, 1));
    private int left;
    private boolean working;
    /** On a client: how long it has been shaking. */
    private int shaking;

    public SoulSieveBlockEntity(BlockPos pos, BlockState state) {
        super(SoulContent.SOUL_SIEVE_ENTITY.get(), pos, state);
    }

    public IItemHandler items() {
        return sand;
    }

    /** Scraps still in the block it sifts, 0 with none. */
    public int left() {
        return left;
    }

    /** Whether souls come out of it now. */
    public boolean working() {
        return working;
    }

    // ---- work ----

    static void tick(Level level, BlockPos pos, BlockState state, SoulSieveBlockEntity sieve) {
        if (level instanceof ServerLevel server) {
            sieve.work(server);
        } else if (sieve.working) {
            sieve.shake(level);
        }
    }

    private void work(ServerLevel level) {
        boolean worked = working;
        boolean sifted = left > 0;
        BlockPos above = worldPosition.above();
        SoulReceiver receiver = level.getBlockEntity(above) instanceof SoulReceiver machine && machine.takesSouls() ? machine : null;
        boolean taken = receiver != null || ThaumicLegacyApi.essentia().brainJarRoom(level, above) > 0;
        if (taken) {
            nextBlock();
        }
        working = taken && left > 0;
        if (working) {
            int scraps = 1 + ThaumicLegacyApi.visNetwork().draw(level, worldPosition, Aspects.get("aer"), MOST_VIS);
            if (receiver != null) {
                receiver.takeSouls(level, scraps);
            } else {
                teach(level, above, scraps);
            }
            left -= scraps;
            if (left <= 0) {
                left = 0;
                pour(level);
                nextBlock();
            }
            setChanged();
        }
        if (working != worked || left > 0 != sifted) {
            show();
        }
    }

    private void nextBlock() {
        if (left == 0 && !sand.extractItem(0, 1, false).isEmpty()) {
            left = SCRAPS;
        }
    }

    private static void teach(ServerLevel level, BlockPos brain, int scraps) {
        int experience = 0;
        for (int i = 0; i < scraps; i++) {
            experience += level.random.nextFloat() < WISDOM ? 1 : 0;
        }
        if (experience > 0) {
            ThaumicLegacyApi.essentia().fillBrainJar(level, brain, experience);
        }
    }

    /** The clean sand goes into what stands below, or falls out. */
    private void pour(ServerLevel level) {
        ItemStack clean = new ItemStack(Items.SAND);
        BlockEntity below = level.getBlockEntity(worldPosition.below());
        if (below != null) {
            IItemHandler slots = below.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null);
            if (slots != null) {
                clean = ItemHandlerHelper.insertItem(slots, clean, false);
            }
        }
        if (!clean.isEmpty()) {
            Vec3 under = Vec3.atBottomCenterOf(worldPosition).subtract(0, EntityType.ITEM.getHeight(), 0);
            boolean free = level.noCollision(EntityType.ITEM.getDimensions().makeBoundingBox(under));
            ItemEntity fallen = new ItemEntity(level, under.x, free ? under.y : worldPosition.getY(), under.z, clean, 0, 0, 0);
            fallen.setDefaultPickUpDelay();
            level.addFreshEntity(fallen);
        }
    }

    /** What it holds falls out as it is broken. */
    void spill(Level level) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), sand.getStackInSlot(0));
        sand.setStackInSlot(0, ItemStack.EMPTY);
    }

    // ---- to the eye ----

    private void shake(Level level) {
        if (++shaking >= SHAKE) {
            shaking = 0;
            level.playLocalSound(worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 1f, 0.5f, false);
        }
    }

    /** How far it is in a shake to and fro, in ticks from 0 to {@link #SHAKE}. */
    public float shaking(float partialTick) {
        return working ? shaking + partialTick : shaking;
    }

    /** How far below its place the grid is. */
    public float gridDepth(float partialTick) {
        return DEPTH / 2 * (1 - Mth.cos(shaking(partialTick) * Mth.TWO_PI / SHAKE));
    }

    /** The souls rise into what stands above. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }

    // ---- window ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.horizonslegacy.soul_sieve");
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inventory, Player player) {
        return new SoulSieveMenu(window, inventory, this, new DataSlot() {
            @Override
            public int get() {
                return left;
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
        tag.put("Sand", sand.serializeNBT());
        tag.putInt("Left", left);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Sand")) {
            sand.deserializeNBT(tag.getCompound("Sand"));
        }
        left = Mth.clamp(tag.getInt("Left"), 0, SCRAPS);
        working = tag.getBoolean("Working");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Left", left);
        tag.putBoolean("Working", working);
        return tag;
    }
}
