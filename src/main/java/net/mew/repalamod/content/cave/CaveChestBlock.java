package net.mew.repalamod.content.cave;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The chest of a sealed room of the caves: it opens once, then stays open and empty. One that is placed is empty. */
public class CaveChestBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final IntegerProperty STRATUM = IntegerProperty.create("stratum", 0, Stratum.values().length - 1);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 14, 15);
    /** The lid is up after that long; the animation goes on. */
    private static final int LID = 30;

    public CaveChestBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OPEN, true).setValue(STRATUM, 0));
    }

    public static BlockState full(Stratum stratum, Direction look) {
        return ModBlocks.CAVE_CHEST.get().defaultBlockState().setValue(FACING, look).setValue(OPEN, false).setValue(STRATUM, stratum.ordinal());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, STRATUM);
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

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            if (state.getValue(OPEN)) player.displayClientMessage(Component.translatable("message.repalamod.cave_chest.empty").withStyle(ChatFormatting.GRAY), true);
            else open(server, state, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void open(ServerLevel level, BlockState state, BlockPos pos, Player player) {
        level.setBlockAndUpdate(pos, state.setValue(OPEN, true));
        level.blockEvent(pos, this, 1, 0);
        level.playSound(null, pos, ModSounds.LOOT_SPAWN.get(), SoundSource.BLOCKS, 1, 1);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 0.8F);
        LootParams loot = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos.getCenter()).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
        var items = level.getServer().getLootData().getLootTable(RepalamodMod.id("chests/fallendor_" + Stratum.values()[state.getValue(STRATUM)].id())).getRandomItems(loot);
        RepalamodMod.queueServerWork(LID, () -> items.forEach(item -> popResourceFromFace(level, pos, Direction.UP, item)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int value) {
        return level.getBlockEntity(pos) instanceof Entity chest && chest.triggerEvent(id, value);
    }

    public static class Entity extends ShownEntity {
        private static final float LENGTH = 103;
        /** Of the client: when its lid went up. A chest that is already open when it is seen shows the end. */
        private long opened = -1;

        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.CAVE_CHEST.get(), pos, state);
        }

        @Override
        public String model() {
            return "cave/chest";
        }

        @Override
        public String animation() {
            return getBlockState().getValue(OPEN) ? "oppening" : "idle";
        }

        @Override
        public float ticks(float partialTick) {
            return opened < 0 || level == null ? LENGTH : Math.min(LENGTH, level.getGameTime() - opened + partialTick);
        }

        @Override
        public boolean triggerEvent(int id, int value) {
            if (id != 1) return super.triggerEvent(id, value);
            if (level != null && level.isClientSide) opened = level.getGameTime();
            return true;
        }

        @Override
        public double size() {
            return 3;
        }
    }
}
