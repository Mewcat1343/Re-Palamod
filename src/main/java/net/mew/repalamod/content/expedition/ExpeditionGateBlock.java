package net.mew.repalamod.content.expedition;

import javax.annotation.Nullable;
import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The pedestal in the middle of a dungeon. A click gathers the team; the dungeon starts from its screen. */
public class ExpeditionGateBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** The guardians, in the order of {@link BossKind#GUARDIANS}, and the sizes. 0 for a pedestal without a dungeon. */
    public static final IntegerProperty DUNGEON = IntegerProperty.create("dungeon", 0, 4), SIZE = IntegerProperty.create("size", 0, 4), HALLS = IntegerProperty.create("halls", 1, Site.MOST_HALLS);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 16, 16);

    public ExpeditionGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(DUNGEON, 0).setValue(SIZE, 0).setValue(HALLS, 1));
    }

    public static BlockState of(BossKind dungeon, int size, int halls) {
        return ModBlocks.EXPEDITION_GATE.get().defaultBlockState().setValue(DUNGEON, BossKind.GUARDIANS.indexOf(dungeon) + 1).setValue(SIZE, size).setValue(HALLS, halls);
    }

    /** The dungeon around a pedestal, null for one that has none. */
    @Nullable
    static Site site(BlockState state, BlockPos pos) {
        if (!state.is(ModBlocks.EXPEDITION_GATE.get()) || state.getValue(DUNGEON) == 0 || state.getValue(SIZE) == 0) return null;
        return Site.of(pos.below(), BossKind.GUARDIANS.get(state.getValue(DUNGEON) - 1), state.getValue(SIZE), state.getValue(HALLS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DUNGEON, SIZE, HALLS);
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

    /** A dungeon keeps its heart. */
    @Override
    @SuppressWarnings("deprecation")
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(SIZE) > 0 ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer visitor) ExpeditionLobbies.join(visitor, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 2; i++) level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5D, pos.getY() + 2.0D, pos.getZ() + 0.5D, random.nextGaussian() * 1.5D, random.nextDouble() - 0.6D, random.nextGaussian() * 1.5D);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, MachineRegistry.EXPEDITION_GATE.get(), (world, pos, at, entity) -> entity.tick(world, pos, at));
    }

    public static class Entity extends ShownEntity {
        @Nullable
        private Site site;

        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.EXPEDITION_GATE.get(), pos, state);
        }

        private void tick(Level level, BlockPos pos, BlockState state) {
            if (level.getGameTime() % 20 != 0) return;
            if (site == null) site = site(state, pos);
            if (site == null) return;
            if (level.isClientSide) ExpeditionNetwork.onSite.accept(site);
            else if (site.first().isShut(level) && Expeditions.at(level, pos) == null) Expeditions.release((ServerLevel) level, site);
        }

        @Override
        public String model() {
            return "dungeon_hub";
        }

        @Override
        public String texture() {
            return "dungeon_hub_" + DungeonChestBlock.kind(getBlockState());
        }

        @Override
        public double size() {
            return 2;
        }
    }
}
