package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class BlackLuckyBlockBlock extends Block {
	public BlackLuckyBlockBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(2f, 5f).requiresCorrectToolForDrops());
	}
}