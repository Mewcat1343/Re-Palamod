package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.common.ForgeHooks;

import org.jetbrains.annotations.Nullable;

/** Mined three times: each one gives a level and empties the ore a little more. The last one leaves cobblestone. */
public class XpOreBlock extends Block {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);

    public XpOreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (player.isCreative() || state.getValue(STAGE) == 2 || !ForgeHooks.isCorrectToolForDrops(state, player)) return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        playerWillDestroy(level, pos, state, player);
        return level.setBlock(pos, state.cycle(STAGE), level.isClientSide ? 11 : 3);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        if (level.isClientSide) return;
        player.giveExperienceLevels(1);
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6F, 0.7F + state.getValue(STAGE) * 0.25F);
    }
}
