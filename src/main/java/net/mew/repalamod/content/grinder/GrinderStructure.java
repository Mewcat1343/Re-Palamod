package net.mew.repalamod.content.grinder;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/** A cube of 3x3x3: lava in the middle, casings in the centre of the faces, frames everywhere else, the grinder in front. */
public final class GrinderStructure {
    private GrinderStructure() {}

    public static boolean isValid(Level level, BlockPos grinder) {
        for (Direction front : Direction.Plane.HORIZONTAL) if (matches(level, grinder, front)) return true;
        return false;
    }

    private static boolean matches(Level level, BlockPos grinder, Direction front) {
        for (var part : parts(front).entrySet()) if (!part.getKey().equals(BlockPos.ZERO) && !isPart(level.getBlockState(grinder.offset(part.getKey())), part.getValue())) return false;
        return true;
    }

    /** Every block of the machine, from the bottom to the top, placed from the grinder itself. */
    public static Map<BlockPos, BlockState> parts(Direction front) {
        Map<BlockPos, BlockState> parts = new LinkedHashMap<>();
        BlockPos center = BlockPos.ZERO.relative(front.getOpposite());
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos pos = center.offset(x, y, z);
            int away = Math.abs(x) + Math.abs(y) + Math.abs(z);
            Block block = pos.equals(BlockPos.ZERO) ? ModBlocks.GRINDER_BLOCK.get() : away == 0 ? Blocks.LAVA : away == 1 ? ModBlocks.GRINDER_CASING_BLOCK.get() : ModBlocks.GRINDER_FRAME_BLOCK.get();
            BlockState state = block.defaultBlockState();
            parts.put(pos, state.hasProperty(GrinderBlock.FACING) ? state.setValue(GrinderBlock.FACING, front) : state);
        }
        return parts;
    }

    /** Lava has to be a source; the side the grinder looks at does not count. */
    public static boolean isPart(BlockState there, BlockState wanted) {
        return there.is(wanted.getBlock()) && (wanted.getFluidState().isEmpty() || there.getFluidState().isSource());
    }
}
