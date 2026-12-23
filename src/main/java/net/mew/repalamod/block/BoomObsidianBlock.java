package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class BoomObsidianBlock extends Block {
	public BoomObsidianBlock() {
		super(BlockBehaviour.Properties.of().strength(55f, 1200f).requiresCorrectToolForDrops());
	}
}