package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.FenceGateBlock;

public class JudeecerisFencegateBlock extends FenceGateBlock {
	public JudeecerisFencegateBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(4f, 15f).noOcclusion().isRedstoneConductor((bs, br, bp) -> false).forceSolidOn(), WoodType.OAK);
	}
}