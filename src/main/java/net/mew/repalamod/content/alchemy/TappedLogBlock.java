package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.HitResult;

/** A log losing its sap: dead wood wins one pixel after the other, then it is a dead log. */
public class TappedLogBlock extends RotatedPillarBlock {
    /** What a whole log holds; a flask takes six of them. */
    public static final int UNITS = 36;
    public static final EnumProperty<Sap> WOOD = EnumProperty.create("wood", Sap.class);
    public static final IntegerProperty SAP = IntegerProperty.create("sap", 1, UNITS - 1);

    public TappedLogBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WOOD, Sap.OSTRYA).setValue(SAP, UNITS - 1));
    }

    /** Takes one unit out of a log. */
    static void draw(Level level, BlockPos pos, BlockState log, Sap sap) {
        int left = (log.hasProperty(SAP) ? log.getValue(SAP) : UNITS) - 1;
        Direction.Axis axis = log.getValue(AXIS);
        level.setBlock(pos, left == 0 ? ModBlocks.DEAD.log().get().defaultBlockState().setValue(AXIS, axis)
                : ModBlocks.TAPPED_LOG.get().defaultBlockState().setValue(AXIS, axis).setValue(WOOD, sap).setValue(SAP, left), Block.UPDATE_ALL);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(WOOD, SAP));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return new ItemStack(state.getValue(WOOD).wood().log().get());
    }
}
