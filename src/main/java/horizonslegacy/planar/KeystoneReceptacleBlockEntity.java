package horizonslegacy.planar;

import horizonslegacy.planar.PlanarGatewayBlock.Part;
import horizonslegacy.planar.plane.PocketPlane;
import horizonslegacy.planar.plane.PocketPlanes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.WandTarget;

/** The keystone of a receptacle and the gateway it holds open (Thaumic Horizons' TileSlot). */
public class KeystoneReceptacleBlockEntity extends ShownBlockEntity implements WandTarget {
    /** Centivis of each primal aspect that a gateway takes to open. */
    public static final int PRICE = 10000;
    private static final ResourceLocation OUTER_LANDS = new ResourceLocation("thaumiclegacy", "outer_lands");
    /** How far below the receptacle the frame's sill lies. */
    private static final int HEIGHT = 4;
    private static final int HALF = 2;

    private ItemStack keystone = ItemStack.EMPTY;
    /** Which of the plane's gateways it holds open, or -1. */
    private int gate = -1;
    private Direction.Axis axis = Direction.Axis.X;
    /** While it changes the frame itself, the frame's blocks do not call back. */
    private boolean building;

    public KeystoneReceptacleBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.KEYSTONE_RECEPTACLE_ENTITY.get(), pos, state);
    }

    public ItemStack keystone() {
        return keystone;
    }

    public boolean open() {
        return gate >= 0;
    }

    /** The direction its frame runs along. */
    public Direction.Axis axis() {
        return axis;
    }

    public int gate() {
        return gate;
    }

    /** Whether it holds this gateway of this plane open. */
    public boolean holds(int plane, int gate) {
        return this.gate == gate && gate >= 0 && PlanarKeystoneItem.plane(keystone) == plane;
    }

    // ---- the keystone ----

    void insert(ItemStack stack) {
        keystone = stack;
        changed();
    }

    /** Takes the keystone out; an open gateway falls shut. */
    ItemStack remove() {
        close();
        ItemStack out = keystone;
        keystone = ItemStack.EMPTY;
        changed();
        return out;
    }

    // ---- the gateway ----

    /** A wand opens the gateway for a hundred vis of each primal aspect. */
    @Override
    public InteractionResult onWand(UseOnContext context) {
        if (keystone.isEmpty() || open()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel here && context.getPlayer() != null) {
            open(here, context.getPlayer(), context.getItemInHand());
        }
        return InteractionResult.sidedSuccess(level != null && level.isClientSide);
    }

    private void open(ServerLevel level, Player player, ItemStack wand) {
        if (PocketPlanes.isPocketPlane(level) || level.dimension().location().equals(OUTER_LANDS)) {
            return;
        }
        PocketPlanes planes = PocketPlanes.of(level.getServer());
        PocketPlane plane = planes.get(PlanarKeystoneItem.plane(keystone));
        Direction.Axis along = framed(level, Direction.Axis.X) ? Direction.Axis.X : framed(level, Direction.Axis.Z) ? Direction.Axis.Z : null;
        if (plane == null || plane.freeGate() < 0 || along == null) {
            return;
        }
        AspectList price = new AspectList();
        for (Aspect primal : Aspects.primals()) {
            price.add(primal, PRICE);
        }
        if (!ThaumicLegacyApi.wands().spend(wand, player, price, true, false)) {
            return;
        }
        axis = along;
        gate = planes.openGate(plane, GlobalPos.of(level.dimension(), worldPosition));
        BlockState curtain = PlanarContent.PLANAR_PORTAL.get().defaultBlockState().setValue(PlanarPortalBlock.AXIS, axis);
        BlockState frame = PlanarContent.PLANAR_GATEWAY.get().defaultBlockState().setValue(PlanarGatewayBlock.AXIS, axis);
        everywhere((pos, part) -> level.setBlock(pos, part == null ? curtain : frame.setValue(PlanarGatewayBlock.PART, part),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        sound(level, LegacyIds.Sounds.WAND, 1, 1);
        changed();
    }

    /** Shuts the gateway: the frame is what it was before, whole, and the plane has a gateway to spare again. */
    void close() {
        if (!open() || building || !(level instanceof ServerLevel here)) {
            return;
        }
        PocketPlanes.of(here.getServer()).closeGate(PlanarKeystoneItem.plane(keystone), gate, GlobalPos.of(level.dimension(), worldPosition));
        gate = -1;
        everywhere((pos, part) -> {
            BlockState now = here.getBlockState(pos);
            if (part == null) {
                if (now.is(PlanarContent.PLANAR_PORTAL.get())) {
                    here.removeBlock(pos, false);
                }
            } else if (now.is(PlanarContent.PLANAR_GATEWAY.get()) || now.isAir()) {
                here.setBlock(pos, block(part).defaultBlockState(), Block.UPDATE_ALL);
            }
        });
        sound(here, LegacyIds.Sounds.CRAFTFAIL, 1, 1);
        changed();
    }

    private interface Visitor {
        void visit(BlockPos pos, @Nullable Part part);
    }

    /** Every place of the gateway but the receptacle's own; the part is null for the opening. */
    private void everywhere(Visitor visitor) {
        building = true;
        try {
            for (int side = -HALF; side <= HALF; side++) {
                for (int down = 0; down <= HEIGHT; down++) {
                    if (side != 0 || down != 0) {
                        visitor.visit(at(axis, side, down), part(side, down));
                    }
                }
            }
        } finally {
            building = false;
        }
    }

    private BlockPos at(Direction.Axis along, int side, int down) {
        return worldPosition.offset(along == Direction.Axis.X ? side : 0, -down, along == Direction.Axis.Z ? side : 0);
    }

    @Nullable
    private static Part part(int side, int down) {
        if (side == -HALF) {
            return down == 0 ? Part.LOW_TOP : down == HEIGHT ? Part.LOW_BOTTOM : Part.LOW;
        }
        if (side == HALF) {
            return down == 0 ? Part.HIGH_TOP : down == HEIGHT ? Part.HIGH_BOTTOM : Part.HIGH;
        }
        return down == HEIGHT ? Part.BOTTOM : down > 0 ? null : side < 0 ? Part.TOP_LOW : Part.TOP_HIGH;
    }

    /** What a part of the frame is while the gateway is shut. */
    private static Block block(Part part) {
        return switch (part) {
            case LOW_TOP, LOW_BOTTOM, HIGH_TOP, HIGH_BOTTOM -> Blocks.LAPIS_BLOCK;
            default -> ForgeRegistries.BLOCKS.getValue(LegacyIds.Blocks.ARCANE_STONE);
        };
    }

    private boolean framed(ServerLevel level, Direction.Axis along) {
        for (int side = -HALF; side <= HALF; side++) {
            for (int down = 0; down <= HEIGHT; down++) {
                if (side == 0 && down == 0) {
                    continue;
                }
                BlockPos pos = at(along, side, down);
                Part part = part(side, down);
                BlockState state = level.getBlockState(pos);
                if (part == null ? !state.isAir() : !state.is(block(part))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The receptacle over a block of an open gateway's frame or curtain, or null. */
    @Nullable
    static KeystoneReceptacleBlockEntity over(Level level, BlockPos pos, Direction.Axis along) {
        for (int side = -HALF; side <= HALF; side++) {
            for (int up = 0; up <= HEIGHT; up++) {
                BlockPos there = pos.offset(along == Direction.Axis.X ? side : 0, up, along == Direction.Axis.Z ? side : 0);
                if (level.isLoaded(there) && level.getBlockEntity(there) instanceof KeystoneReceptacleBlockEntity receptacle && receptacle.open() && receptacle.axis == along) {
                    return receptacle;
                }
            }
        }
        return null;
    }

    // ---- saving and showing ----

    @Override
    protected void saveShown(CompoundTag tag) {
        tag.put("keystone", keystone.save(new CompoundTag()));
        tag.putInt("gate", gate);
        tag.putString("axis", axis.getName());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        keystone = ItemStack.of(tag.getCompound("keystone"));
        gate = tag.contains("gate") ? tag.getInt("gate") : -1;
        axis = "z".equals(tag.getString("axis")) ? Direction.Axis.Z : Direction.Axis.X;
    }
}
