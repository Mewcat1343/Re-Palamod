package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.machine.MachineBlock;
import net.mew.repalamod.content.machine.MachineBlockEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The cracker and the crusher of geodes, drawn by their animated models. */
public class GeodeMachineBlock extends MachineBlock {
    public GeodeMachineBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends MachineBlockEntity> machine) {
        super(properties, machine);
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }
}
