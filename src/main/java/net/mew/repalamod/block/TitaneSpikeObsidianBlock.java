package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class TitaneSpikeObsidianBlock extends Block {
	public TitaneSpikeObsidianBlock() {
		super(BlockBehaviour.Properties.of().strength(50f, 1200f).requiresCorrectToolForDrops());
	}
}