package horizonslegacy.construct;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

/** What dispensers do with this area's things (Thaumic Horizons' registerDispenserBehavior): alchemite is lit, eggs fly, boats are launched. */
final class ConstructDispensers {
    private ConstructDispensers() {
    }

    /** Main thread, once the items exist. */
    static void register() {
        DispenserBlock.registerBehavior(ConstructContent.INCUBATED_EGG.get(), new AbstractProjectileDispenseBehavior() {
            @Override
            protected Projectile getProjectile(Level level, Position at, ItemStack stack) {
                IncubatedEggEntity egg = new IncubatedEggEntity(level, at.x(), at.y(), at.z());
                egg.setItem(stack);
                return egg;
            }
        });
        DispenserBlock.registerBehavior(ConstructContent.ALCHEMITE.get(), new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos front = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                AlchemiteBlock.light(source.getLevel(), front, null);
                source.getLevel().playSound(null, front, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1f, 1f);
                stack.shrink(1);
                return stack;
            }
        });
        DispenserBlock.registerBehavior(ConstructContent.GREATWOOD_BOAT.get(), new Launch());
        DispenserBlock.registerBehavior(ConstructContent.THAUMIUM_BOAT.get(), new Launch());
    }

    /** Sets a boat on the fluid in front of the dispenser or under that, if that boat floats on it; else throws the item out. */
    private static final class Launch extends DefaultDispenseItemBehavior {
        private final DispenseItemBehavior throwing = new DefaultDispenseItemBehavior();

        @Override
        public ItemStack execute(BlockSource source, ItemStack stack) {
            Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
            Level level = source.getLevel();
            BlockPos front = source.getPos().relative(facing);
            Boat boat = ((SwiftBoatItem) stack.getItem()).boatAt(level, Vec3.ZERO, facing.toYRot());
            double up;
            if (boat.canBoatInFluid(level.getFluidState(front))) {
                up = 1;
            } else if (level.getBlockState(front).isAir() && boat.canBoatInFluid(level.getFluidState(front.below()))) {
                up = 0;
            } else {
                return throwing.dispense(source, stack);
            }
            double out = 0.5625 + boat.getBbWidth() / 2;
            boat.moveTo(source.x() + facing.getStepX() * out, source.y() + facing.getStepY() * 1.125f + up, source.z() + facing.getStepZ() * out, facing.toYRot(), 0f);
            level.addFreshEntity(boat);
            stack.shrink(1);
            return stack;
        }
    }
}
