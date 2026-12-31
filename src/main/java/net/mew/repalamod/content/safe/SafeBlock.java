package net.mew.repalamod.content.safe;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.content.chest.MetalChestBlock;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.scores.Team;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Opens and breaks only for the one who placed it and for their faction. No hopper empties it, no explosion opens it. */
public class SafeBlock extends MetalChestBlock {
    public SafeBlock(Properties properties, int slots) {
        super(properties, slots);
    }

    /** Always true without an owner: a safe placed by a machine or a command belongs to nobody. */
    public static boolean mayOpen(Player player, BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SafeBlockEntity safe) || safe.owner() == null) return true;
        UUID owner = safe.owner();
        if (owner.equals(player.getUUID()) || player.isCreative() && player.hasPermissions(2)) return true;
        if (!(player instanceof ServerPlayer member)) {
            // the client only knows the teams, one for each faction
            Team team = player.level().getScoreboard().getPlayersTeam(safe.ownerName());
            return team != null && team == player.getTeam();
        }
        Faction faction = Factions.of(member.server).of(member);
        return faction != null && faction.members().containsKey(owner);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof SafeBlockEntity safe) safe.setOwner(player.getUUID(), player.getGameProfile().getName());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide || mayOpen(player, level, pos)) return super.use(state, level, pos, player, hand, hit);
        String owner = level.getBlockEntity(pos) instanceof SafeBlockEntity safe ? safe.ownerName() : "?";
        player.displayClientMessage(Component.translatable("message.repalamod.safe", owner).withStyle(ChatFormatting.RED), true);
        level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.CONSUME;
    }

    /** The client learns the owner with the block entity: it shows no cracks to a thief. */
    @Override
    @SuppressWarnings("deprecation")
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return mayOpen(player, level, pos) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
    }

    /** Tools that break without waiting for the cracks stop here. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean harvest, FluidState fluid) {
        return mayOpen(player, level, pos) && super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    /** Its door is in front. */
    @Override
    protected boolean lidBlocked(Level level, BlockPos pos) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SafeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return null;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Details.line("tooltip.repalamod.safe", slots));
    }
}
