package net.mew.repalamod.content.machine;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Turns the harvest of the modded crops into metal. Glows while it works. */
public class CrusherBlock extends MachineBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CrusherBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(LIT) ? 9 : 0), CrusherBlockEntity::new);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT));
    }
}
