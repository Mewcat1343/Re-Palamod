package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class CorruptedOreBlock extends Block {
	public CorruptedOreBlock() {
		super(BlockBehaviour.Properties.of().strength(3f, 4.5f).requiresCorrectToolForDrops());
	}
}