package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class GreenPaladiumBlockBlock extends Block {
	public GreenPaladiumBlockBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(8f, 30f).requiresCorrectToolForDrops());
	}
}