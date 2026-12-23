package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class BigTNTBlock extends Block {
	public BigTNTBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.GRASS).strength(0f, 5f));
	}
}