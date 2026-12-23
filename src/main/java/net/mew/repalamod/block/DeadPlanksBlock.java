package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class DeadPlanksBlock extends Block {
	public DeadPlanksBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(3f, 15f));
	}
}