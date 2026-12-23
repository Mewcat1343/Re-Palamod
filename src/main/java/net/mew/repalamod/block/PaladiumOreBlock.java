package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class PaladiumOreBlock extends Block {
	public PaladiumOreBlock() {
		super(BlockBehaviour.Properties.of().strength(5f, 15f).requiresCorrectToolForDrops());
	}
}