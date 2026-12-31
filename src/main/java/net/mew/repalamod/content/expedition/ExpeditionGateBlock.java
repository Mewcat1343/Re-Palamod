package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.decor.FacingBlock;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

/** A click gathers the team; the dungeon starts from its screen. The gate of an entrance found in the world leads to one dungeon of one size, the crafted one to all of them. */
public class ExpeditionGateBlock extends FacingBlock {
    /** 0 for the crafted gate. Then the guardians, in the order of {@link BossKind#GUARDIANS}, and the sizes. */
    public static final IntegerProperty DUNGEON = IntegerProperty.create("dungeon", 0, 4), SIZE = IntegerProperty.create("size", 0, 4);

    public ExpeditionGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DUNGEON, 0).setValue(SIZE, 0));
    }

    public static BlockState of(BossKind dungeon, int size) {
        return ModBlocks.EXPEDITION_GATE.get().defaultBlockState().setValue(DUNGEON, BossKind.GUARDIANS.indexOf(dungeon) + 1).setValue(SIZE, size);
    }

    @Nullable
    static BossKind dungeon(BlockState state) {
        int dungeon = state.hasProperty(DUNGEON) ? state.getValue(DUNGEON) : 0;
        return dungeon == 0 ? null : BossKind.GUARDIANS.get(dungeon - 1);
    }

    static int size(BlockState state) {
        return state.hasProperty(SIZE) ? state.getValue(SIZE) : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DUNGEON, SIZE);
    }

    /** An entrance stays where it is. */
    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return size(state) > 0 ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer visitor) ExpeditionLobbies.join(visitor, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ParticleTypes.PORTAL, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble() * 1.4D, pos.getZ() + random.nextDouble(), random.nextGaussian() * 0.3D, 0.2D, random.nextGaussian() * 0.3D);
    }
}
