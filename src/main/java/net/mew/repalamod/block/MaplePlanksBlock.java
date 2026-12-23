package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class MaplePlanksBlock extends Block {
	public MaplePlanksBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(4f, 15f));
	}
}