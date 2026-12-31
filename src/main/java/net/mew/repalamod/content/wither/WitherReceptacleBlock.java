package net.mew.repalamod.content.wither;

import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Where a gem becomes a Wither. The player who puts it in stays within six blocks until the end; further away, they have
 * a minute to come back or the gem is lost. Explosions wear it down before they break it.
 */
public class WitherReceptacleBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final int RANGE = 6, PATIENCE = 1200, HEALTH = 15_000;
    /** Of the Withers around it, each second. */
    private static final float CARE = 2.0F;

    public WitherReceptacleBlock(Properties properties) {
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.WITHER_RECEPTACLE.get(), (world, pos, at, entity) -> entity.tick((ServerLevel) world));
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Entity entity)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof WitherGemItem gem)) {
            if (hand == InteractionHand.OFF_HAND || player.getOffhandItem().getItem() instanceof WitherGemItem) return InteractionResult.PASS;
            if (!level.isClientSide) tell(player, entity.busy() ? "busy" : "empty", ChatFormatting.GRAY);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!Profiles.server().is(Toggle.WITHER_GEMS) || level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
        } else if (entity.busy()) {
            tell(player, "busy", ChatFormatting.RED);
        } else if (!level.noCollision(new AABB(pos.above()).inflate(0.2D, 0, 0.2D).expandTowards(0, 2.5D, 0).move(0, 0.05D, 0))) {
            tell(player, "room", ChatFormatting.RED);
        } else {
            entity.start(player, held.split(1), gem.kind());
            if (player.getAbilities().instabuild) held.grow(1);
            if (gem.kind().seconds >= 300) level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.repalamod.receptacle.major", player.getDisplayName(), Component.translatable(gem.kind().translationKey())).withStyle(ChatFormatting.DARK_PURPLE), false);
        }
        return InteractionResult.CONSUME;
    }

    private static void tell(Player player, String what, ChatFormatting color) {
        player.displayClientMessage(Component.translatable("message.repalamod.receptacle." + what).withStyle(color), true);
    }

    /** Broken only once its health is gone. */
    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (level.getBlockEntity(pos) instanceof Entity entity && entity.wear(explosion)) return;
        super.onBlockExploded(state, level, pos, explosion);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        return !(entity instanceof WitherBoss);
    }

    public static class Entity extends ShownEntity {
        private ItemStack gem = ItemStack.EMPTY;
        @Nullable
        private UUID caller;
        private int left, away, health = HEALTH;
        private boolean paused;
        private long worn;

        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.WITHER_RECEPTACLE.get(), pos, state);
        }

        public boolean busy() {
            return !gem.isEmpty();
        }

        public int left() {
            return left;
        }

        void start(Player player, ItemStack stack, WitherKind kind) {
            gem = stack;
            caller = player.getUUID();
            left = kind.seconds * 20;
            away = 0;
            paused = false;
            level.playSound(null, worldPosition, SoundEvents.WITHER_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.6F);
            show();
        }

        /** False when nothing is left of it. */
        private boolean wear(Explosion explosion) {
            if (level.getGameTime() == worn) return true;
            worn = level.getGameTime();
            health -= explosion.getExploder() instanceof WitherBoss ? 500 : 1500;
            setChanged();
            show();
            return health > 0;
        }

        private void tick(ServerLevel level) {
            boolean second = level.getGameTime() % 20 == 0;
            if (second) for (WitherBoss wither : level.getEntitiesOfClass(WitherBoss.class, new AABB(worldPosition).inflate(RANGE))) if (wither.getInvulnerableTicks() == 0) wither.heal(CARE);
            if (!busy()) return;
            ServerPlayer player = caller == null ? null : level.getPlayerByUUID(caller) instanceof ServerPlayer near ? near : level.getServer().getPlayerList().getPlayer(caller);
            boolean here = player != null && player.isAlive() && player.level() == level && player.distanceToSqr(worldPosition.getCenter()) <= (RANGE + 0.5D) * (RANGE + 0.5D);
            if (!here) {
                if (away++ == 0) {
                    paused = true;
                    show();
                    if (player != null) player.sendSystemMessage(Component.translatable("message.repalamod.receptacle.away").withStyle(ChatFormatting.RED));
                }
                if (away < PATIENCE) return;
                if (player != null) player.sendSystemMessage(Component.translatable("message.repalamod.receptacle.lost").withStyle(ChatFormatting.RED));
                level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
                clear();
                return;
            }
            away = 0;
            left--;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D, 1, 0.25D, 0.1D, 0.25D, 0.02D);
            if (paused || left % 20 == 0) {
                paused = false;
                show();
            }
            if (left % 100 == 0) level.playSound(null, worldPosition, SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 2.0F, 0.5F);
            if (left > 0) return;
            WitherKind kind = gem.getItem() instanceof WitherGemItem item ? item.kind() : WitherKind.NORMAL;
            clear();
            WitherGemItem.summon(level, worldPosition.above(), kind);
        }

        private void clear() {
            gem = ItemStack.EMPTY;
            caller = null;
            left = away = 0;
            paused = false;
            show();
        }

        private void show() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override
        public String model() {
            return busy() ? "block/wither_receptacle_on" : "block/wither_receptacle_off";
        }

        @Override
        public String texture() {
            return "block/wither_receptacle";
        }

        @Override
        public Component label() {
            if (busy()) return Component.literal(String.format(java.util.Locale.ROOT, "%d:%02d", Mth.positiveCeilDiv(left, 20) / 60, Mth.positiveCeilDiv(left, 20) % 60)).withStyle(paused ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE);
            return health < HEALTH ? Component.translatable("message.repalamod.receptacle.health", health, HEALTH).withStyle(ChatFormatting.RED) : CommonComponents.EMPTY;
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            if (busy()) tag.put("gem", gem.save(new CompoundTag()));
            if (caller != null) tag.putUUID("caller", caller);
            tag.putInt("left", left);
            tag.putInt("away", away);
            tag.putInt("health", health);
            tag.putBoolean("paused", paused);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            gem = ItemStack.of(tag.getCompound("gem"));
            caller = tag.hasUUID("caller") ? tag.getUUID("caller") : null;
            left = tag.getInt("left");
            away = tag.getInt("away");
            health = tag.contains("health") ? tag.getInt("health") : HEALTH;
            paused = tag.getBoolean("paused");
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag tag = new CompoundTag();
            saveAdditional(tag);
            tag.remove("caller");
            return tag;
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
