package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

public class TitaneOreBlock extends Block {
	public TitaneOreBlock() {
		super(BlockBehaviour.Properties.of().strength(3.05f, 5.5f).requiresCorrectToolForDrops());
	}
}