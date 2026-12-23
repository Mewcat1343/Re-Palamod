package net.mew.repalamod.grinder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;

public final class GrinderStructure {
    private static final Set<ResourceLocation> FRAME = ids("grinder_frame_block", "grinder_frame");
    private static final Set<ResourceLocation> CASING = ids("grinder_casing_block", "grinder_casing");

    private GrinderStructure() {}

    private static Set<ResourceLocation> ids(String... paths) {
        Set<ResourceLocation> set = new HashSet<>();
        for (String path : paths) set.add(new ResourceLocation("repalamod", path));
        return set;
    }

    private static boolean is(Level level, BlockPos pos, Set<ResourceLocation> ids) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
        return key != null && ids.contains(key);
    }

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
                    if (!is(level, pos, casing ? CASING : FRAME)) return false;
                }
            }
        }
        return true;
    }
}