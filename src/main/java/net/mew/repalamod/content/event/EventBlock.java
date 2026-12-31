package net.mew.repalamod.content.event;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

/** The middle of an event: the crate, the core of the meteorite, the flag, the totem or the pedestal of the egg. Nobody breaks it. */
public class EventBlock extends BaseEntityBlock {
    public static final EnumProperty<EventKind> KIND = EnumProperty.create("kind", EventKind.class);
    /** Only for the egg: somebody has it. */
    public static final BooleanProperty TAKEN = BooleanProperty.create("taken");
    private static final VoxelShape CRATE = box(1, 0, 1, 15, 14, 15), CORE = box(0, 0, 0, 16, 16, 16), FLAG = box(6, 0, 6, 10, 24, 10), TOTEM = box(2, 0, 2, 14, 24, 14), EGG = box(1, 0, 1, 15, 24, 15), PEDESTAL = box(1, 0, 1, 15, 13, 15);

    public EventBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(KIND, EventKind.SUPPLY).setValue(TAKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, TAKEN);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(KIND)) {
            case SUPPLY -> CRATE;
            case METEOR -> CORE;
            case HILL -> FLAG;
            case TOTEM -> TOTEM;
            case EGG -> state.getValue(TAKEN) ? PEDESTAL : EGG;
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof EventEntity place) place.touch(server);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof EventEntity place) place.strike(server);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EventEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.EVENT.get(), EventEntity::tick);
    }
}
