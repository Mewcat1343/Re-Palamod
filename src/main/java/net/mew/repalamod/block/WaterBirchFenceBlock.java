package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.FenceBlock;

public class WaterBirchFenceBlock extends FenceBlock {
	public WaterBirchFenceBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.NETHER_WOOD).strength(2f).noOcclusion().isRedstoneConductor((bs, br, bp) -> false).forceSolidOn());
	}
}