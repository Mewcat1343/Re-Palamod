package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class MegaBoomObsidianBlock extends Block {
	public MegaBoomObsidianBlock() {
		super(BlockBehaviour.Properties.of().strength(60f, 1250f).requiresCorrectToolForDrops());
	}
}