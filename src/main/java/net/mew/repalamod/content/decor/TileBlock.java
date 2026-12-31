package net.mew.repalamod.content.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A quarter of a picture of two blocks by two: its place in the world decides which. */
public class TileBlock extends Block {
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    public TileBlock(Properties properties) {
        super(properties);
    }

    /** Counted from the west, then from the north. */
    public static int part(BlockPos pos) {
        return (pos.getX() & 1) + 2 * (pos.getZ() & 1);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PART, part(context.getClickedPos()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }
}
