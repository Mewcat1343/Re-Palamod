package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class JacarandaPlanksBlock extends Block {
	public JacarandaPlanksBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(4f, 15f).requiresCorrectToolForDrops());
	}
}