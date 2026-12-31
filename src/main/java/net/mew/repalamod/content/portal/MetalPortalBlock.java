package net.mew.repalamod.content.portal;

import net.mew.repalamod.content.travel.Combat;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/** What fills a lit frame. Whoever crosses it comes out of the other end. */
public class MetalPortalBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<PortalMetal> METAL = EnumProperty.create("metal", PortalMetal.class);
    private static final VoxelShape ALONG_X = Block.box(0, 0, 6, 16, 16, 10), ALONG_Z = Block.box(6, 0, 0, 10, 16, 16);
    private static final int REST = 60;

    public MetalPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(METAL, PortalMetal.AMETHYST));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    /** Goes out as soon as the frame is open. */
    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (side.getAxis().isHorizontal() && side.getAxis() != state.getValue(AXIS)) return state;
        boolean holds = neighbour.is(this) ? neighbour.getValue(METAL) == state.getValue(METAL) : isFrame(neighbour);
        return holds ? state : Blocks.AIR.defaultBlockState();
    }

    private static boolean isFrame(BlockState state) {
        return state.is(ModBlocks.AMETHYST_PORTAL_BLOCK.get()) || state.is(ModBlocks.TITANE_PORTAL_BLOCK.get()) || state.is(ModBlocks.PALADIUM_PORTAL_BLOCK.get())
                || state.is(ModBlocks.ENDIUM_PORTAL_BLOCK.get()) || state.is(ModBlocks.ENDIUM_PORTAL_ANGLE.get()) || state.is(ModBlocks.ENDIUM_PORTAL_HEART.get());
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel server) || entity.isPassenger() || entity.isVehicle() || !entity.canChangeDimensions()) return;
        // standing in the portal keeps it closed: one must step out first
        if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown(REST);
            return;
        }
        // no way out of a fight, as for the commands
        if (entity instanceof ServerPlayer player && Combat.holds(player)) {
            entity.setPortalCooldown(REST);
            return;
        }
        PortalFrame here = PortalFrame.around(server, pos);
        if (here == null) return;
        entity.setPortalCooldown(REST);
        GlobalPos end = PortalLinks.of(server).other(GlobalPos.of(server.dimension(), here.base()));
        if (end == null) {
            tell(entity, "message.repalamod.portal.alone");
            return;
        }
        ServerLevel target = server.getServer().getLevel(end.dimension());
        PortalFrame there = target == null ? null : PortalFrame.around(target, end.pos());
        if (there == null || !target.getBlockState(end.pos()).is(this)) {
            tell(entity, "message.repalamod.portal.broken");
            return;
        }
        Direction out = there.axis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        if (!free(target, end.pos().relative(out)) && free(target, end.pos().relative(out.getOpposite()))) out = out.getOpposite();
        Vec3 place = Vec3.atBottomCenterOf(free(target, end.pos().relative(out)) ? end.pos().relative(out) : end.pos());
        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.2F);
        entity.teleportTo(target, place.x, place.y, place.z, Set.of(), out.toYRot(), entity.getXRot());
        entity.setPortalCooldown(REST);
        entity.resetFallDistance();
        target.playSound(null, end.pos(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.2F);
    }

    private static boolean free(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    private static void tell(Entity entity, String key) {
        if (entity instanceof Player player) player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) level.addParticle(new DustParticleOptions(Vec3.fromRGB24(state.getValue(METAL).color).toVector3f(), 1.0F), pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0, 0);
        if (random.nextInt(200) == 0) level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.3F, 1.2F, false);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        boolean turned = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return turned ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, METAL);
    }
}
