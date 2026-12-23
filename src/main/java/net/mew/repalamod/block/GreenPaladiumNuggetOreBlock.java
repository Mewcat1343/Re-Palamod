package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LevelReader;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.core.BlockPos;

public class GreenPaladiumNuggetOreBlock extends Block {
	public GreenPaladiumNuggetOreBlock() {
		super(BlockBehaviour.Properties.of().strength(6f, 17f).requiresCorrectToolForDrops());
	}

	@Override
	public int getExpDrop(BlockState state, LevelReader level, RandomSource randomSource, BlockPos pos, int fortuneLevel, int silkTouchLevel) {
		return Mth.randomBetweenInclusive(randomSource, 0, 8);
	}
}