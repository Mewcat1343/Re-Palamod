package net.mew.repalamod.content.lucky;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Looks like a block of paladium, and goes elsewhere when it is broken: fifteen times, or until silk touch takes it. */
public class FakePaladiumBlock extends Block {
    private static final IntegerProperty MOVES = BlockStateProperties.AGE_15;
    private static final int RANGE = 21;

    public FakePaladiumBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MOVES, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MOVES);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        boolean caught = player.isCreative() || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, player.getMainHandItem()) > 0;
        BlockPos next = caught || state.getValue(MOVES) == 15 || !(level instanceof ServerLevel server) ? null : elsewhere(server, player, pos);
        if (next == null) return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(next, state.cycle(MOVES));
        Vec3 from = pos.getCenter(), way = next.getCenter().subtract(from);
        int steps = (int) way.length();
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.add(way.scale((double) i / Math.max(1, steps)));
            ((ServerLevel) level).sendParticles(DustParticleOptions.REDSTONE, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0);
        }
        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 1.0F);
        return false;
    }

    /** On the ground close to the same height, never in the place of something. */
    @Nullable
    private static BlockPos elsewhere(ServerLevel level, Player player, BlockPos pos) {
        for (int i = 0; i < 80; i++) {
            BlockPos column = pos.offset(level.random.nextInt(2 * RANGE + 1) - RANGE, 0, level.random.nextInt(2 * RANGE + 1) - RANGE);
            if (column.equals(pos) || !level.isLoaded(column)) continue;
            for (int up = 12; up >= -12; up--) {
                BlockPos to = column.above(up);
                if (level.isInWorldBounds(to) && free(level, to) && free(level, to.above()) && level.getBlockState(to.below()).isFaceSturdy(level, to.below(), Direction.UP) && level.mayInteract(player, to)) return to;
            }
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty();
    }
}
