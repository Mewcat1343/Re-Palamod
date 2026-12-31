package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.Nullable;

/** Holds blocks and lays them out in a line while it has a redstone signal, then takes them back. */
public class DrawbridgeBlock extends DirectionalBlock implements EntityBlock {
    public DrawbridgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DrawbridgeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != MachineRegistry.DRAWBRIDGE.get()) return null;
        return (world, pos, blockState, entity) -> ((DrawbridgeBlockEntity) entity).serverTick();
    }

    /** Blocks in hand go in; an empty hand takes them back. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof DrawbridgeBlockEntity bridge)) return InteractionResult.PASS;
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack taken = bridge.take();
                if (taken.isEmpty()) player.displayClientMessage(Component.translatable("message.repalamod.drawbridge.empty", DrawbridgeBlockEntity.LENGTH), true);
                else ItemHandlerHelper.giveItemToPlayer(player, taken);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!DrawbridgeBlockEntity.accepts(level, pos, held)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack left = bridge.insert(held.copy());
            if (!player.getAbilities().instabuild) player.setItemInHand(hand, left);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DrawbridgeBlockEntity bridge) popResource(level, pos, bridge.take());
        super.onRemove(state, level, pos, newState, moved);
    }
}
