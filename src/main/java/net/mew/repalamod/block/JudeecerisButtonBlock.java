package net.mew.repalamod.block;

import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.ButtonBlock;

public class JudeecerisButtonBlock extends ButtonBlock {
	public JudeecerisButtonBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.WOOD).strength(4f, 15f).noCollission().pushReaction(PushReaction.DESTROY).isRedstoneConductor((bs, br, bp) -> false), BlockSetType.OAK, 30, true);
	}
}