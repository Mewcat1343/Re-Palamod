package net.mew.repalamod.content.block;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** A log or wood block that an axe turns into its stripped version. */
public class StrippableBlock extends RotatedPillarBlock {
    private final Supplier<? extends Block> stripped;

    public StrippableBlock(Supplier<? extends Block> stripped, Properties properties) {
        super(properties);
        this.stripped = stripped;
    }

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
        if (action == ToolActions.AXE_STRIP && context.getItemInHand().canPerformAction(action)) {
            return stripped.get().withPropertiesOf(state);
        }
        return super.getToolModifiedState(state, context, action, simulate);
    }
}
