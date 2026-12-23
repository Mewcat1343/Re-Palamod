package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class PaladiumBlockBlock extends Block {
	public PaladiumBlockBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(6f, 30f).requiresCorrectToolForDrops());
	}
}