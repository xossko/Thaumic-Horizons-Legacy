package horizonslegacy.planar;

import horizonslegacy.core.MachineBlock;
import horizonslegacy.focus.Dissolve;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;

/** A cloud of a pocket plane: anything goes through it, each kind rains something of its own (Thaumic Horizons' BlockCloud). */
public class CloudBlock extends MachineBlock implements LiquidBlockContainer {
    /** The kinds, in Thaumic Horizons' order. */
    public enum Kind {
        PLAIN(false), PLASMA(true), THUNDER(false), ACID(false), ALLOY(true), TUMOROUS(false), VIS(true), GLYPH(true), SPORE(false), ANIMUS(true);

        /** Whether the cloud itself shines. */
        public final boolean glows;

        Kind(boolean glows) {
            this.glows = glows;
        }

        public String id() {
            return switch (this) {
                case PLAIN -> "cloud";
                case THUNDER -> "thundercloud";
                default -> name().toLowerCase(Locale.ROOT) + "_cloud";
            };
        }
    }

    /** One of the many clouds of a plane's vault: it has nothing to keep and rains on its column now and then, not every moment. */
    public static final BooleanProperty VAULT = BooleanProperty.create("vault");

    /** The vis of air a wand gathers a cloud with, in centivis. */
    private static final int GATHER = 100;

    private final Kind kind;

    public CloudBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(VAULT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VAULT);
    }

    public Kind kind() {
        return kind;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(VAULT) ? null : new CloudBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, PlanarContent.CLOUD_ENTITY.get(), CloudBlockEntity::serverTick);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(VAULT);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (CloudBlockEntity.raining(level)) {
            CloudBlockEntity.wet(level, kind, pos);
        }
    }

    /** Whoever has learned how gathers a cloud with a wand, for one vis of air. */
    InteractionResult gather(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !ThaumicLegacyApi.knowledge().isComplete(player, "planarClouds")) {
            return InteractionResult.PASS;
        }
        BlockPos pos = context.getClickedPos();
        if (context.getLevel() instanceof ServerLevel level) {
            if (!level.mayInteract(player, pos) || !ThaumicLegacyApi.wands().spend(context.getItemInHand(), player,
                    new AspectList().add(Aspects.get("aer"), GATHER), false, false)) {
                return InteractionResult.FAIL;
            }
            level.removeBlock(pos, false);
            CloudBlockEntity.release(level, Vec3.atCenterOf(pos), new ItemStack(this));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** Plasma and molten alloys burn what flies through them, acid eats it. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide) {
            return;
        }
        if (kind == Kind.PLASMA || kind == Kind.ALLOY) {
            entity.setSecondsOnFire(6);
        } else if (kind == Kind.ACID) {
            entity.hurt(Dissolve.source(level), 1);
        }
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    /** No liquid washes it away. */
    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    /** No faces inside a bank of one kind. */
    @Override
    public boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
        return neighbour.is(this) || super.skipRendering(state, neighbour, side);
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1f;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
