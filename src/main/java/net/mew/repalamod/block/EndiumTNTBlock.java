package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class EndiumTNTBlock extends Block {
	public EndiumTNTBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.GRASS).instabreak());
	}
}