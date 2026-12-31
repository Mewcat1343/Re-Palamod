package net.mew.repalamod.content.tool;

import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Sows the seeds of the inventory on a square of farmland. Seeds in the other hand are used first. */
public class SeedplanterItem extends RepairableItem {
    private final int radius;

    public SeedplanterItem(Properties properties, int area, Supplier<Item> repairItem) {
        super(properties, repairItem);
        this.radius = area / 2;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        if (!Profiles.of(level).is(Toggle.SEEDPLANTERS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;

        ItemStack tool = context.getItemInHand();
        BlockPos center = context.getClickedPos().above();
        int planted = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            ItemStack seeds = seeds(player);
            if (seeds.isEmpty() || tool.isEmpty()) break;
            BlockState crop = crop(seeds);
            if (crop == null || !level.isEmptyBlock(pos) || !crop.canSurvive(level, pos)) continue;
            if (!FactionEvents.mayBuild(player, level, pos) || !player.mayUseItemAt(pos, Direction.UP, seeds)) continue;
            level.setBlockAndUpdate(pos, crop);
            if (!player.getAbilities().instabuild) seeds.shrink(1);
            tool.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(context.getHand()));
            planted++;
        }
        if (planted == 0) return InteractionResult.FAIL;
        level.playSound(null, center, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.CONSUME;
    }

    private static ItemStack seeds(Player player) {
        if (crop(player.getOffhandItem()) != null) return player.getOffhandItem();
        Inventory inventory = player.getInventory();
        for (ItemStack stack : inventory.items) {
            if (crop(stack) != null) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    private static BlockState crop(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock block ? block.defaultBlockState() : null;
    }
}
