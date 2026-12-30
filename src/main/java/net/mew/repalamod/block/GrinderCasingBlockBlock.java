package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class GrinderCasingBlockBlock extends Block {
	public GrinderCasingBlockBlock() {
		super(BlockBehaviour.Properties.of().strength(1.5f, 7.5f).requiresCorrectToolForDrops());
	}
}