package net.mew.repalamod.content.grinder;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;


public final class GrinderStructure {
    private GrinderStructure() {}

    public static boolean isValid(Level level, BlockPos controller) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos center = controller.relative(dir);
            FluidState fluid = level.getFluidState(center);
            if (fluid.isSource() && fluid.getType().isSame(Fluids.LAVA) && matches(level, center, controller)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(Level level, BlockPos center, BlockPos controller) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (pos.equals(controller)) continue;
                    boolean casing = (dy == 0 && Math.abs(dx) + Math.abs(dz) == 1)
                            || (dy != 0 && dx == 0 && dz == 0);
                    if (!level.getBlockState(pos).is((casing ? ModBlocks.GRINDER_CASING_BLOCK : ModBlocks.GRINDER_FRAME_BLOCK).get())) return false;
                }
            }
        }
        return true;
    }
}
