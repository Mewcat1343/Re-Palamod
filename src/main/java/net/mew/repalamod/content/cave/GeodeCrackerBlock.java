package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** The geode crusher of Paladium: one geode at a time, no fuel. */
public class GeodeCrackerBlock extends BaseEntityBlock {
    private static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 16, 16);
    private static final int TIME = 60;

    public GeodeCrackerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.GEODE_CRACKER.get(), (at, pos, each, cracker) -> cracker.work());
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && level.getBlockEntity(pos) instanceof Entity cracker) {
            if (!cracker.geode.isEmpty()) return InteractionResult.CONSUME;
            if (!(held.getItem() instanceof GeodeItem geode) || geode.opened) {
                player.displayClientMessage(Component.translatable("message.repalamod.geode_cracker").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            cracker.geode = held.copyWithCount(1);
            cracker.left = TIME;
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, pos, ModSounds.GEODE_CRACKER.get(), SoundSource.BLOCKS, 0.8F, 1);
            cracker.changed();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity cracker && !cracker.geode.isEmpty()) popResource(level, pos, cracker.geode);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends ShownEntity {
        private ItemStack geode = ItemStack.EMPTY;
        private int left;

        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.GEODE_CRACKER.get(), pos, state);
        }

        private void changed() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }

        void work() {
            if (geode.isEmpty() || --left > 0 || level == null) return;
            if (geode.getItem() instanceof GeodeItem item) popResourceFromFace(level, worldPosition, getBlockState().getValue(FACING), new ItemStack(item.rarity.opened()));
            geode = ItemStack.EMPTY;
            changed();
        }

        /** At rest it holds no geode. */
        @Override
        public String model() {
            return geode.isEmpty() ? "cave/geode_cracker" : "cave/geode_cracker_on";
        }

        @Override
        public String texture() {
            return "cave/geode_cracker";
        }

        @Override
        public String animation() {
            return geode.isEmpty() ? "off" : "on";
        }

        @Override
        public double size() {
            return 3;
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.put("Geode", geode.save(new CompoundTag()));
            tag.putInt("Left", left);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            geode = ItemStack.of(tag.getCompound("Geode"));
            left = tag.getInt("Left");
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
