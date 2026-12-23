package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;

public class OstryaPlanksBlock extends Block {
	public OstryaPlanksBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(5f, 15f));
	}
}