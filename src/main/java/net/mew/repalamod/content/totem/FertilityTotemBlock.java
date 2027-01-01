package net.mew.repalamod.content.totem;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The totem of the farmers, two blocks high: paladium ingots go in, the crops around grow fast. */
@SuppressWarnings("deprecation")
public class FertilityTotemBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 16, 12);

    public FertilityTotemBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    /** Two fields never overlap. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) return null;
        int apart = 2 * FertilityTotemEntity.REACH;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-apart, -1, -apart), pos.offset(apart, 1, apart))) {
            if (!level.isLoaded(near) || !level.getBlockState(near).is(this)) continue;
            if (context.getPlayer() != null && !level.isClientSide) context.getPlayer().displayClientMessage(Component.translatable("totem.repalamod.close", apart).withStyle(ChatFormatting.RED), true);
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState near, LevelAccessor level, BlockPos pos, BlockPos nearPos) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        return side == (lower ? Direction.UP : Direction.DOWN) && !(near.is(this) && near.getValue(HALF) != state.getValue(HALF)) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER || level.getBlockState(pos.below()).is(this);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos foot = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (!(level.getBlockEntity(foot) instanceof FertilityTotemEntity totem)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.PALADIUM_INGOT.get())) {
            int taken = totem.feed(player.isShiftKeyDown() ? held.getCount() : 1);
            if (taken > 0) level.playSound(null, foot, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.6F, 1.4F);
            if (!player.getAbilities().instabuild) held.shrink(taken);
        } else if (player.isShiftKeyDown()) {
            totem.show(server);
        }
        player.displayClientMessage(totem.fuel() == 0 ? Component.translatable("totem.repalamod.empty").withStyle(ChatFormatting.RED) : Component.translatable("totem.repalamod.fuel", totem.fuel(), FertilityTotemEntity.FUEL, totem.left()).withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    /** What has not burnt comes back. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof FertilityTotemEntity totem && totem.fuel() > 1) popResource(level, pos, new ItemStack(ModItems.PALADIUM_INGOT.get(), totem.fuel() - 1));
        super.onRemove(state, level, pos, next, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new FertilityTotemEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != MachineRegistry.FERTILITY_TOTEM.get() ? null : (world, pos, blockState, entity) -> ((FertilityTotemEntity) entity).tick((ServerLevel) world);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Details.line("tooltip.repalamod.fertility_totem"));
    }
}
