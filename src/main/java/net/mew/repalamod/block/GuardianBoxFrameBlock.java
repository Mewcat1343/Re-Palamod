package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class GuardianBoxFrameBlock extends Block {
	public GuardianBoxFrameBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.NETHERRACK).strength(2f, 6f).requiresCorrectToolForDrops());
	}
}