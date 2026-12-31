package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A machine of 3x3x3 blocks: a liquid in its heart, its own block in the middle of a side, {@code face} in the middle of
 * the others and {@code edge} everywhere else.
 */
public record Multiblock(String id, Supplier<? extends Block> machine, Supplier<? extends Block> face, Supplier<? extends Block> edge, Supplier<? extends Block> heart, Supplier<? extends Item> bucket) {
    /** Set by the client, which shows what is missing. */
    public static Missing onIncomplete = (shape, pos, front) -> {};

    public interface Missing {
        void show(Multiblock shape, BlockPos pos, Direction front);
    }

    public boolean isValid(Level level, BlockPos machine) {
        for (Direction front : Direction.Plane.HORIZONTAL) if (matches(level, machine, front)) return true;
        return false;
    }

    private boolean matches(Level level, BlockPos machine, Direction front) {
        for (var part : parts(front).entrySet()) if (!part.getKey().equals(BlockPos.ZERO) && !isPart(level.getBlockState(machine.offset(part.getKey())), part.getValue())) return false;
        return true;
    }

    /** Every block of the machine, from the bottom to the top, placed from its own block. */
    public Map<BlockPos, BlockState> parts(Direction front) {
        Map<BlockPos, BlockState> parts = new LinkedHashMap<>();
        BlockPos center = BlockPos.ZERO.relative(front.getOpposite());
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos pos = center.offset(x, y, z);
            int away = Math.abs(x) + Math.abs(y) + Math.abs(z);
            BlockState state = (pos.equals(BlockPos.ZERO) ? machine : away == 0 ? heart : away == 1 ? face : edge).get().defaultBlockState();
            if (state.hasProperty(BlockStateProperties.FACING)) state = state.setValue(BlockStateProperties.FACING, front);
            else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, front);
            parts.put(pos, state);
        }
        return parts;
    }

    /** The liquid has to be a source; the side the machine looks at does not count. */
    public static boolean isPart(BlockState there, BlockState wanted) {
        return there.is(wanted.getBlock()) && (wanted.getFluidState().isEmpty() || there.getFluidState().isSource());
    }
}
