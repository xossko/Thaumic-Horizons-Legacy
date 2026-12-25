package horizonslegacy.focus;

import horizonslegacy.focus.client.FocusParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The glimmer of an orb of light (Thaumic Horizons' TileLight): wisps in its colour that swell and go, black as soot for black. */
public class LightOrbBlockEntity extends BlockEntity {
    /** The most ticks between two wisps: each lives three times as long, so the orb never goes out. */
    private static final int PAUSE = 13;
    private int wait;

    public LightOrbBlockEntity(BlockPos pos, BlockState state) {
        super(FocusContent.LIGHT_ORB_ENTITY.get(), pos, state);
    }

    static void glimmer(Level level, BlockPos pos, BlockState state, LightOrbBlockEntity orb) {
        if (--orb.wait <= 0) {
            orb.wait = 1 + level.random.nextInt(PAUSE);
            DyeColor dye = state.getValue(LightOrbBlock.COLOR);
            FocusParticles.orb(level, new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), IlluminationFocus.light(dye), dye == DyeColor.BLACK);
        }
    }
}
