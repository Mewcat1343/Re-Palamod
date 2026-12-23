package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class EndiumBlockBlock extends Block {
	public EndiumBlockBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(7f, 30f).requiresCorrectToolForDrops());
	}
}