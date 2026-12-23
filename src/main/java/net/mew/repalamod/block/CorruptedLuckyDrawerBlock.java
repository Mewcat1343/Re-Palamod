package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class CorruptedLuckyDrawerBlock extends Block {
	public CorruptedLuckyDrawerBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.NETHER_WOOD).strength(2f, 5f).requiresCorrectToolForDrops());
	}
}