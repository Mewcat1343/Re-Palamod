package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class DeepslatePaladiumOreBlock extends Block {
	public DeepslatePaladiumOreBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.DEEPSLATE).strength(6.25f, 16.5f).requiresCorrectToolForDrops());
	}
}