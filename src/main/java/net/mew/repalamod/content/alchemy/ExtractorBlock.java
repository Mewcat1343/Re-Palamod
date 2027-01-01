package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The tap of the alchemists, against a log: the flask hung under it fills with sap. It faces away from the log. */
public class ExtractorBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final int USES = 144;
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");
    private static final VoxelShape NORTH = box(5, 0, 5, 11, 14, 16), SOUTH = box(5, 0, 0, 11, 14, 11), WEST = box(5, 0, 5, 16, 14, 11), EAST = box(0, 0, 5, 11, 14, 11);

    public ExtractorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(RUNNING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RUNNING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        BlockState state = defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** It hangs on the block behind it. */
    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = state.getValue(FACING);
        BlockPos behind = pos.relative(side.getOpposite());
        return level.getBlockState(behind).isFaceSturdy(level, behind, side);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction side, BlockState near, LevelAccessor level, BlockPos pos, BlockPos nearPos) {
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, near, level, pos, nearPos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof ExtractorEntity tap) tap.setDamage(stack.getDamageValue());
    }

    /** A click hangs a flask or takes it back. */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof ExtractorEntity tap)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean flask = held.getItem() instanceof FlaskItem;
        if (tap.flask().isEmpty() && !flask) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer worker)) return InteractionResult.SUCCESS;
        ItemStack hung = tap.take(worker);
        if (flask) {
            tap.hang(held.copyWithCount(1));
            held.shrink(1);
        }
        if (!hung.isEmpty()) ItemHandlerHelper.giveItemToPlayer(player, hung, player.getInventory().selected);
        level.playSound(null, pos, flask ? SoundEvents.GLASS_PLACE : SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7F, 1.2F);
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        ItemStack tap = new ItemStack(this);
        if (loot.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ExtractorEntity entity) tap.setDamageValue(entity.damage());
        return List.of(tap);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof ExtractorEntity tap && !tap.flask().isEmpty()) popResource(level, pos, tap.flask());
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(RUNNING)) level.addParticle(ParticleTypes.DRIPPING_OBSIDIAN_TEAR, pos.getX() + 0.5D, pos.getY() + 0.36D, pos.getZ() + 0.5D, 0, 0, 0);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExtractorEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != MachineRegistry.EXTRACTOR.get() ? null : (world, pos, blockState, entity) -> ((ExtractorEntity) entity).tick();
    }

}
