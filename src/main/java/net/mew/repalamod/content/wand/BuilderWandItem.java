package net.mew.repalamod.content.wand;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class BuilderWandItem extends Item {
    private static final int MAX_SOUNDS = 6;

    private final int maxBlocks;
    private final int color;

    public BuilderWandItem(int maxBlocks, int color) {
        this(maxBlocks, color, Rarity.COMMON);
    }

    public BuilderWandItem(int maxBlocks, int color, Rarity rarity) {
        super(new Item.Properties().stacksTo(1).rarity(rarity));
        this.maxBlocks = maxBlocks;
        this.color = color;
    }

    public int maxBlocks() {
        return maxBlocks;
    }

    public int color() {
        return color;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!Profiles.of(level).is(Toggle.BUILDER_WANDS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockPos clicked = ctx.getClickedPos();
        Direction face = ctx.getClickedFace();
        Item blockItem = level.getBlockState(clicked).getBlock().asItem();
        if (blockItem == Items.AIR) return InteractionResult.FAIL;

        int available = WandShape.available(player, blockItem);
        if (available == 0) {
            player.displayClientMessage(Component.translatable("message.repalamod.builder_wand.not_enough_blocks").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }

        List<BlockPos> targets = WandShape.compute(level, clicked, face, Math.min(maxBlocks, available));
        boolean creative = player.getAbilities().instabuild;
        int placed = 0;
        int sounds = 0;
        for (BlockPos target : targets) {
            BlockPos support = target.relative(face.getOpposite());
            ItemStack one = new ItemStack(blockItem);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(support).relative(face, 0.5D), face, support, false);
            InteractionResult result = one.useOn(new UseOnContext(level, player, ctx.getHand(), one, hit));
            if (!result.consumesAction()) continue;

            if (!creative) WandShape.take(player, blockItem);
            placed++;

            if (sounds < MAX_SOUNDS && player instanceof ServerPlayer serverPlayer) {
                BlockState state = level.getBlockState(target);
                SoundType type = state.getSoundType();
                serverPlayer.connection.send(new ClientboundSoundPacket(
                        Holder.direct(type.getPlaceSound()), SoundSource.BLOCKS,
                        target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D,
                        (type.getVolume() + 1.0F) / 2.0F, type.getPitch() * 0.8F, level.random.nextLong()));
                sounds++;
            }
        }
        return placed > 0 ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }
}
