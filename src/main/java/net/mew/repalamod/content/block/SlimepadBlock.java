package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Nothing stops who walks into it: they are thrown up and to the side the player looked at when placing it,
 * or to the other side if they sneaked. A redstone signal switches it off.
 */
public class SlimepadBlock extends HalfTransparentBlock {
    /** Eighths of a turn from the south, as the yaw of a player. */
    public static final IntegerProperty WAY = IntegerProperty.create("way", 0, 7);
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class, DyeColor.LIME, DyeColor.BLACK, DyeColor.BLUE, DyeColor.BROWN, DyeColor.CYAN,
            DyeColor.MAGENTA, DyeColor.ORANGE, DyeColor.PINK, DyeColor.PURPLE, DyeColor.RED, DyeColor.WHITE, DyeColor.YELLOW);
    private static final double HEIGHT = 9;
    private static final String TOUCHED = "repalamodSlimepad";
    private static final VoxelShape SHAPE = box(1.5D, 0, 1.5D, 14.5D, HEIGHT, 14.5D);
    /** Of each tick inside, as on Paladium, and where it stops growing. */
    private static final double PUSH = 0.2D, MOST_SIDE = 1.6D, MOST_UP = 0.9D;

    public SlimepadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WAY, 0).setValue(COLOR, DyeColor.LIME));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WAY, COLOR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        int way = Mth.floor(context.getRotation() / 45.0F + 0.5F);
        return defaultBlockState().setValue(WAY, way + (context.getPlayer() != null && context.getPlayer().isShiftKeyDown() ? 4 : 0) & 7);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Movement belongs to the client for players and to the server for the rest: both sides run this. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.getY() > pos.getY() + HEIGHT / 16.0D || level.hasNeighborSignal(pos)) return;
        double angle = state.getValue(WAY) * Math.PI / 4;
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(limited(motion.x - Math.sin(angle) * PUSH), Math.min(Math.max(motion.y, 0) + PUSH, MOST_UP), limited(motion.z + Math.cos(angle) * PUSH));
        entity.resetFallDistance();
        if (level.isClientSide) return;
        // each time it is touched, and not at each tick spent inside
        long now = level.getGameTime(), last = entity.getPersistentData().getLong(TOUCHED);
        entity.getPersistentData().putLong(TOUCHED, now);
        if (now - last > 3 || now < last) level.playSound(null, pos, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 1.0F, 1.3F);
    }

    private static double limited(double speed) {
        return Mth.clamp(speed, -MOST_SIDE, MOST_SIDE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return Dyes.paint(state, COLOR, level, pos, player, hand);
    }
}
