package net.mew.repalamod.content.mount;

import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The manager of a stable. It stands on a square of hay, three to seven blocks wide, with foundations around it and a
 * fence on each of them. The mounts put in it become tame; the larger the hay, the more it keeps.
 */
public class BarnBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 9, 16);
    private static final int[] ROOM = {4, 8, 14, 20, 30};

    public BarnBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH));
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
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.BARN.get(), (world, pos, at, entity) -> entity.tick());
    }

    /** The mounts that a stable of this side keeps. */
    public static int room(int side) {
        return side < 3 || side > 7 ? 0 : ROOM[side - 3];
    }

    /** The hay of a stable: its corner and its side. {@code problem} is a message, empty when all is well. */
    public record Plan(BlockPos corner, int side, String problem, int found, int wanted) {}

    public static Plan plan(Level level, BlockPos manager) {
        BlockPos under = manager.below();
        if (!hay(level, under)) return new Plan(under, 0, "hay", 0, 1);
        int west = 0, east = 0, north = 0, south = 0;
        while (west < 8 && hay(level, under.west(west + 1))) west++;
        while (east < 8 && hay(level, under.east(east + 1))) east++;
        while (north < 8 && hay(level, under.north(north + 1))) north++;
        while (south < 8 && hay(level, under.south(south + 1))) south++;
        int side = west + east + 1;
        BlockPos corner = under.offset(-west, 0, -north);
        if (side != north + south + 1 || side < 3 || side > 7) return new Plan(corner, side, "square", side, north + south + 1);
        int bales = 0, bases = 0, fences = 0;
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(side - 1, 0, side - 1))) if (hay(level, pos)) bales++;
        if (bales < side * side) return new Plan(corner, side, "hole", bales, side * side);
        for (int x = -1; x <= side; x++) {
            for (int z = -1; z <= side; z++) {
                if (x != -1 && x != side && z != -1 && z != side) continue;
                BlockPos pos = corner.offset(x, 0, z);
                if (level.getBlockState(pos).is(ModBlocks.BARN_FOUNDATION.get())) bases++;
                if (level.getBlockState(pos.above()).is(ModBlocks.BARN_FENCE.get())) fences++;
            }
        }
        int around = (side + 1) * 4;
        if (bases < around) return new Plan(corner, side, "foundations", bases, around);
        return fences < around ? new Plan(corner, side, "fences", fences, around) : new Plan(corner, side, "", side, side);
    }

    private static boolean hay(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.HAY_BLOCK);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer visitor) || !(level.getBlockEntity(pos) instanceof Entity stable)) return InteractionResult.sidedSuccess(level.isClientSide);
        if (!Profiles.server().is(Toggle.MOUNTS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        Plan plan = plan(level, pos);
        if (!plan.problem.isEmpty()) {
            Mounts.tell(visitor, "stable." + plan.problem, ChatFormatting.RED, plan.found, plan.wanted);
            return InteractionResult.CONSUME;
        }
        stable.fit(plan);
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.MOUNT_GEMSTONE.get())) stable.add(visitor, held);
        Mounts.sync(visitor, pos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity stable) {
            for (MountData mount : stable.mounts) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), gem(mount));
        }
        super.onRemove(state, level, pos, now, moved);
    }

    private static ItemStack gem(MountData mount) {
        return ((MountGemItem) ModItems.MOUNT_GEMSTONE.get()).of(mount);
    }

    public static class Entity extends ShownEntity {
        /** Two mounts are healed at once. */
        private static final int PATIENTS = 2, BEAT = 20;
        private final List<MountData> mounts = new ArrayList<>();
        private BlockPos corner = BlockPos.ZERO;
        private int side;

        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.BARN.get(), pos, state);
        }

        @Override
        public String model() {
            return "mount/barn_manager";
        }

        @Override
        public double size() {
            return 8;
        }

        public List<MountData> mounts() {
            return mounts;
        }

        public int side() {
            return side;
        }

        /** Of the hay, from the block of the manager. */
        public BlockPos corner() {
            return corner;
        }

        public void fit(Plan plan) {
            corner = plan.corner.subtract(worldPosition);
            side = plan.side;
            show();
        }

        @Nullable
        private MountData find(String id) {
            for (MountData mount : mounts) if (mount.id.toString().equals(id)) return mount;
            return null;
        }

        /** A mount that enters a stable is tame from then on. */
        public boolean add(ServerPlayer player, ItemStack gem) {
            if (mounts.size() >= room(side)) {
                Mounts.tell(player, "stable.full", ChatFormatting.RED);
                return false;
            }
            MountData mount = MountGemItem.open(gem, level.random);
            boolean wild = !mount.tame;
            mount.tame = true;
            mounts.add(mount);
            if (!player.getAbilities().instabuild) gem.shrink(1);
            if (wild) Mounts.tell(player, "stable.tamed", ChatFormatting.GREEN, mount.title());
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
            show();
            return true;
        }

        private boolean incubator() {
            for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(corner).offset(-1, 1, -1), worldPosition.offset(corner).offset(side, 2, side))) if (level.getBlockState(pos).is(ModBlocks.BARN_INCUBATOR.get())) return true;
            return false;
        }

        void answer(ServerPlayer player, Mounts.Ask ask) {
            if (!plan(level, worldPosition).problem.isEmpty()) return;
            MountData mount = find(ask.text());
            switch (ask.action()) {
                case STABLE_ADD -> {
                    ItemStack gem = player.getInventory().items.stream().filter(stack -> stack.is(ModItems.MOUNT_GEMSTONE.get())).findFirst().orElse(ItemStack.EMPTY);
                    if (gem.isEmpty()) Mounts.tell(player, "stable.no_gem", ChatFormatting.RED);
                    else add(player, gem);
                }
                case STABLE_STORE -> {
                    if (mounts.size() >= room(side)) Mounts.tell(player, "stable.full", ChatFormatting.RED);
                    else if (Mounts.mount(player) != null) mounts.add(Mounts.release(player));
                }
                case STABLE_TAKE -> {
                    if (mount == null || busy(player, mount)) return;
                    mounts.remove(mount);
                    ItemStack gem = gem(mount);
                    if (!player.getInventory().add(gem)) player.drop(gem, false);
                }
                case STABLE_EQUIP -> {
                    if (mount == null || busy(player, mount)) return;
                    if (Mounts.equip(player, mount)) mounts.remove(mount);
                    else Mounts.tell(player, "stable.equipped", ChatFormatting.RED);
                }
                case STABLE_FEED -> {
                    if (mount != null) Mounts.feed(player, mount, ask.number());
                }
                case STABLE_HEAL -> {
                    if (mount == null) return;
                    int left = Math.round((mount.maxHealth() - mount.health) / mount.maxHealth() / MountData.CARE * MountData.CARE_TICKS) - mount.care;
                    if (!incubator()) Mounts.tell(player, "stable.no_incubator", ChatFormatting.RED);
                    else if (left <= 0) Mounts.tell(player, "stable.healthy", ChatFormatting.RED);
                    else if (mount.care == 0 && mounts.stream().filter(other -> other.care > 0).count() >= PATIENTS) Mounts.tell(player, "stable.patients", ChatFormatting.RED, PATIENTS);
                    else if (!Mounts.spend(player, ModItems.BANDAGE.get().getDefaultInstance())) Mounts.tell(player, "stable.no_bandage", ChatFormatting.RED);
                    else {
                        mount.care += MountData.CARE_TICKS;
                        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1.0F, 1.2F);
                    }
                }
                default -> {}
            }
            show();
        }

        private static boolean busy(ServerPlayer player, MountData mount) {
            if (mount.care > 0) Mounts.tell(player, "stable.care", ChatFormatting.RED);
            return mount.care > 0;
        }

        /** The care stops without the incubator, and goes on once it is back. */
        private void tick() {
            if (level.getGameTime() % BEAT != 0 || mounts.stream().noneMatch(mount -> mount.care > 0) || !incubator()) return;
            heal(BEAT);
        }

        public void heal(int ticks) {
            for (MountData mount : mounts) {
                int spent = Math.min(mount.care, ticks);
                if (spent == 0) continue;
                mount.care -= spent;
                mount.heal(mount.maxHealth() * MountData.CARE * spent / MountData.CARE_TICKS);
                if (mount.health >= mount.maxHealth()) mount.care = 0;
            }
            show();
        }

        private void show() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            ListTag list = new ListTag();
            for (MountData mount : mounts) list.add(mount.save());
            tag.put("Mounts", list);
            tag.putInt("Side", side);
            tag.putLong("Corner", corner.asLong());
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            mounts.clear();
            for (Tag mount : tag.getList("Mounts", Tag.TAG_COMPOUND)) mounts.add(MountData.load((CompoundTag) mount));
            side = tag.getInt("Side");
            corner = BlockPos.of(tag.getLong("Corner"));
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(16, 3, 16);
        }
    }
}
