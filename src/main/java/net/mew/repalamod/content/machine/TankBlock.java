package net.mew.repalamod.content.machine;

import net.mew.repalamod.content.block.SeeThroughBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

/** Stores one fluid. Filled and emptied with buckets or pipes; an empty hand reads the level. */
public class TankBlock extends SeeThroughBlock implements EntityBlock {
    private final int buckets;

    public TankBlock(Properties properties, int buckets) {
        super(properties);
        this.buckets = buckets;
    }

    public int buckets() {
        return buckets;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TankBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TankBlockEntity tank)) return InteractionResult.PASS;
        if (FluidUtil.getFluidHandler(player.getItemInHand(hand)).isPresent()) {
            if (!level.isClientSide) FluidUtil.interactWithFluidHandler(player, hand, tank.tank());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            FluidStack fluid = tank.tank().getFluid();
            player.displayClientMessage(fluid.isEmpty() ? Component.translatable("message.repalamod.tank.empty", buckets)
                    : Component.translatable("message.repalamod.tank", fluid.getDisplayName(), fluid.getAmount() / 1000.0D, buckets), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TankBlockEntity tank) || tank.tank().isEmpty()) return 0;
        return 1 + (int) (14L * tank.tank().getFluidAmount() / tank.tank().getCapacity());
    }
}
