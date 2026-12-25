package horizonslegacy.planar;

import horizonslegacy.planar.plane.PlaneTravel;
import horizonslegacy.planar.plane.PocketPlane;
import horizonslegacy.planar.plane.PocketPlanes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The curtain of an open gateway (Thaumic Horizons' BlockPortalTH). */
public class PlanarPortalBlock extends Block implements LiquidBlockContainer {
    /** The direction the curtain runs along. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** Which of a pocket plane's four gateways it belongs to; 0 outside the planes. */
    public static final IntegerProperty GATE = IntegerProperty.create("gate", 0, 3);
    private static final VoxelShape ALONG_X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape ALONG_Z = box(6, 0, 0, 10, 16, 16);

    public PlanarPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(GATE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, GATE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    /** Takes a player on foot to the other side. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel here) || !PlaneTravel.mayGo(entity)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) entity;
        PocketPlanes planes = PocketPlanes.of(here.getServer());
        if (PocketPlanes.isPocketPlane(level)) {
            PocketPlane plane = planes.at(pos);
            if (plane != null) {
                planes.travel().leave(player, plane, state.getValue(GATE));
            }
            return;
        }
        KeystoneReceptacleBlockEntity receptacle = KeystoneReceptacleBlockEntity.over(level, pos, state.getValue(AXIS));
        PocketPlane plane = receptacle == null ? null : planes.get(PlanarKeystoneItem.plane(receptacle.keystone()));
        if (plane != null) {
            planes.travel().enter(player, plane, receptacle.gate());
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        for (int i = 0; i < 4; i++) {
            int side = random.nextBoolean() ? 1 : -1;
            double out = random.nextFloat() * 2 * side;
            double off = 0.5 + 0.25 * side;
            double drift = (random.nextFloat() - 0.5) * 0.5;
            level.addParticle(ParticleTypes.PORTAL, pos.getX() + (alongX ? random.nextFloat() : off), pos.getY() + random.nextFloat(),
                    pos.getZ() + (alongX ? off : random.nextFloat()), alongX ? drift : out, (random.nextFloat() - 0.5) * 0.5, alongX ? out : drift);
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    /** No liquid flows into it. */
    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }
}
