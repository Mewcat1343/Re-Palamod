package net.mew.repalamod.content.block;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.job.JobEvents;
import net.mew.repalamod.content.job.JobSources;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Berries full of experience, picked with a right click. They come back by themselves, in the light. */
public class XpBushBlock extends Block {
    public static final BooleanProperty RIPE = BooleanProperty.create("ripe");
    private static final int GROWTH = 12, MIN_XP = 8, MAX_XP = 20;

    public XpBushBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RIPE, false));
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RIPE) && level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(GROWTH) == 0) level.setBlock(pos, state.setValue(RIPE, true), 2);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(RIPE);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(RIPE)) return super.use(state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server) {
            ExperienceOrb.award(server, Vec3.atCenterOf(pos.relative(hit.getDirection())), MIN_XP + level.random.nextInt(MAX_XP - MIN_XP + 1));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            level.setBlock(pos, state.setValue(RIPE, false), 2);
            if (player instanceof ServerPlayer worker) JobEvents.pay(worker, JobSources.find(JobSources.Way.HARVEST, RepalamodMod.id("xp_bush")), 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RIPE);
    }
}
