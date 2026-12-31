package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Drops experience, with Silk Touch too: these ores always drop their raw form. */
public class OreBlock extends Block {
    private final int minXp;
    private final int maxXp;

    public OreBlock(Properties properties, int minXp, int maxXp) {
        super(properties);
        this.minXp = minXp;
        this.maxXp = maxXp;
    }

    @Override
    public int getExpDrop(BlockState state, LevelReader level, RandomSource random, BlockPos pos, int fortune, int silkTouch) {
        return Mth.randomBetweenInclusive(random, minXp, maxXp);
    }
}
