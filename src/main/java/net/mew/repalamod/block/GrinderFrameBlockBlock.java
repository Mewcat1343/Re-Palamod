package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class GrinderFrameBlockBlock extends Block {
	public GrinderFrameBlockBlock() {
		super(BlockBehaviour.Properties.of().strength(1.5f, 7f).requiresCorrectToolForDrops());
	}
}