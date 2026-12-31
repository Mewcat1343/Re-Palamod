package net.mew.repalamod.content.travel;

import net.mew.repalamod.content.block.FacingBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** A click leads to the land of the gate, or back. */
public class GateBlock extends FacingBlock {
    private static final int REST = 40;

    private final Supplier<GateWorld> land;
    private final ParticleOptions particle;

    public GateBlock(Properties properties, Supplier<GateWorld> land, ParticleOptions particle) {
        super(properties);
        this.land = land;
        this.particle = particle;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer traveller && !player.getCooldowns().isOnCooldown(asItem())) {
            player.getCooldowns().addCooldown(asItem(), REST);
            land.get().travel(traveller, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Over there the gates belong to the land: they are neither placed nor taken, or each trip would give a new one. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return land.get().is(context.getLevel()) ? null : super.getStateForPlacement(context);
    }

    @Override
    @SuppressWarnings("deprecation")
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return land.get().is(player.level()) ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(particle, pos.getX() + random.nextDouble(), pos.getY() + 0.8, pos.getZ() + random.nextDouble(), random.nextGaussian() * 0.3, 0.3, random.nextGaussian() * 0.3);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.repalamod." + asItem()).withStyle(ChatFormatting.GRAY));
    }
}
