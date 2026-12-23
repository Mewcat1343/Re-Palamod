package net.mew.repalamod.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.FenceBlock;

public class JacarandaFenceBlock extends FenceBlock {
	public JacarandaFenceBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(4f, 15f).noOcclusion().isRedstoneConductor((bs, br, bp) -> false).forceSolidOn());
	}
}