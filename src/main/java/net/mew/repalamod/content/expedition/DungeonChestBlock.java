package net.mew.repalamod.content.expedition;

import java.util.List;
import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** In chains until the guardian falls; then everyone in the team has their own prizes in it. */
public class DungeonChestBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LOCKED = BlockStateProperties.LOCKED;
    private static final IntegerProperty DUNGEON = ExpeditionGateBlock.DUNGEON;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 15, 16);
    private static final List<String> KINDS = List.of("nimbria", "manelios", "nimbria", "talikus", "vitalys");

    public DungeonChestBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LOCKED, true).setValue(DUNGEON, 0));
    }

    static BlockState of(BossKind kind, Direction look) {
        return ModBlocks.DUNGEON_CHEST.get().defaultBlockState().setValue(FACING, look).setValue(DUNGEON, BossKind.GUARDIANS.indexOf(kind) + 1);
    }

    /** The texture that goes with a number of the state. */
    static String kind(BlockState state) {
        return KINDS.get(state.getValue(DUNGEON));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOCKED, DUNGEON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    /** The clicks of the team go to the dungeon before they come here. */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.repalamod.expedition.chained").withStyle(ChatFormatting.RED), true);
        else level.playLocalSound(pos, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.8F, 0.8F, false);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static class Entity extends ShownEntity {
        /** Of the client: when its lid went up, -1 while it is down. */
        private long opened = -1;

        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.DUNGEON_CHEST.get(), pos, state);
        }

        @Override
        public String model() {
            return "dungeon_chest";
        }

        @Override
        public String texture() {
            return "dungeon_chest_" + kind(getBlockState());
        }

        @Override
        public String animation() {
            if (getBlockState().getValue(LOCKED)) return "locked";
            return opened < 0 ? "idle" : "open";
        }

        /** The lid stays up. */
        @Override
        public float ticks(float partialTick) {
            return opened < 0 || level == null ? 0 : Math.min(15.0F, level.getGameTime() - opened + partialTick);
        }

        @Override
        public boolean triggerEvent(int id, int value) {
            if (id != 1) return super.triggerEvent(id, value);
            if (level != null && level.isClientSide) opened = value == 1 ? level.getGameTime() : -1;
            return true;
        }

        @Override
        public double size() {
            return 2;
        }
    }
}
