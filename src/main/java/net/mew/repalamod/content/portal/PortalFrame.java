package net.mew.repalamod.content.portal;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** A standing square of five blocks, empty inside. {@code base} is the middle of the lowest row of the hole. */
public record PortalFrame(BlockPos base, Direction.Axis axis, PortalMetal metal) {
    private static final int HALF = 2, HEIGHT = 3;

    private Direction side() {
        return Direction.get(Direction.AxisDirection.POSITIVE, axis);
    }

    /** Looks for the frame around a block of the frame or of the hole. */
    @Nullable
    public static PortalFrame around(BlockGetter level, BlockPos pos) {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            Direction side = Direction.get(Direction.AxisDirection.POSITIVE, axis);
            for (int x = -HALF; x <= HALF; x++) {
                for (int y = -HEIGHT; y <= 1; y++) {
                    BlockPos base = pos.relative(side, x).above(y);
                    for (PortalMetal metal : PortalMetal.values()) {
                        PortalFrame frame = new PortalFrame(base, axis, metal);
                        if (frame.standsIn(level)) return frame;
                    }
                }
            }
        }
        return null;
    }

    public boolean standsIn(BlockGetter level) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int y = -1; y <= HEIGHT; y++) {
                BlockState state = level.getBlockState(base.relative(side(), x).above(y));
                boolean edge = Math.abs(x) == HALF || y == -1 || y == HEIGHT;
                if (edge ? !state.is(expected(x, y)) : !state.isAir() && !state.is(ModBlocks.METAL_PORTAL.get())) return false;
            }
        }
        return true;
    }

    /** Endium wants angles in the corners and a heart above the hole. */
    public Block expected(int x, int y) {
        return switch (metal) {
            case AMETHYST -> ModBlocks.AMETHYST_PORTAL_BLOCK.get();
            case TITANE -> ModBlocks.TITANE_PORTAL_BLOCK.get();
            case PALADIUM -> ModBlocks.PALADIUM_PORTAL_BLOCK.get();
            case ENDIUM -> Math.abs(x) == HALF && (y == -1 || y == HEIGHT) ? ModBlocks.ENDIUM_PORTAL_ANGLE.get() : x == 0 && y == HEIGHT ? ModBlocks.ENDIUM_PORTAL_HEART.get() : ModBlocks.ENDIUM_PORTAL_BLOCK.get();
        };
    }

    public void build(Level level) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int y = -1; y <= HEIGHT; y++) {
                if (Math.abs(x) == HALF || y == -1 || y == HEIGHT) level.setBlockAndUpdate(base.relative(side(), x).above(y), expected(x, y).defaultBlockState());
            }
        }
    }

    public void light(Level level) {
        BlockState film = ModBlocks.METAL_PORTAL.get().defaultBlockState().setValue(MetalPortalBlock.AXIS, axis).setValue(MetalPortalBlock.METAL, metal);
        for (int x = 1 - HALF; x < HALF; x++) for (int y = 0; y < HEIGHT; y++) level.setBlock(base.relative(side(), x).above(y), film, 18);
    }
}
