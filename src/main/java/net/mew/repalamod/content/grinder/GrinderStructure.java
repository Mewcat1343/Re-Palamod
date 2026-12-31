package net.mew.repalamod.content.grinder;

import net.mew.repalamod.content.block.Multiblock;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/** Lava in the middle, casings in the centre of the faces, frames everywhere else, the grinder in front. */
public final class GrinderStructure {
    public static final Multiblock SHAPE = new Multiblock("grinder", ModBlocks.GRINDER_BLOCK, ModBlocks.GRINDER_CASING_BLOCK, ModBlocks.GRINDER_FRAME_BLOCK, () -> Blocks.LAVA, () -> Items.LAVA_BUCKET);

    private GrinderStructure() {}

    public static boolean isValid(Level level, BlockPos grinder) {
        return SHAPE.isValid(level, grinder);
    }

    public static Map<BlockPos, BlockState> parts(Direction front) {
        return SHAPE.parts(front);
    }
}
