package net.mew.repalamod.content.treasure;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Keeps the experience of a player, up to thirty levels. Sneaking gives it back. */
public class FlaskItem extends Item {
    /** What a player needs to go from 0 to level 30. */
    public static final int CAPACITY = 1395;
    private static final String STORED = "StoredXp";

    public FlaskItem(Properties properties) {
        super(properties);
    }

    public static int stored(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, Math.min(CAPACITY, stack.getTag().getInt(STORED))) : 0;
    }

    /** From 0, empty, to 1, full. */
    public static float fill(ItemStack stack) {
        return stored(stack) / (float) CAPACITY;
    }

    /** The points of the player, from the level and the bar: the game keeps no exact total. */
    public static int points(Player player) {
        int level = player.experienceLevel;
        double base = level <= 16 ? level * level + 6.0D * level : level <= 31 ? 2.5D * level * level - 40.5D * level + 360.0D : 4.5D * level * level - 162.5D * level + 2220.0D;
        return (int) base + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int stored = stored(stack);
        int moved = player.isSecondaryUseActive() ? -stored : Math.min(CAPACITY - stored, points(player));
        if (moved == 0) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer) {
            if (moved > 0) take(player, moved);
            else player.giveExperiencePoints(-moved);
            stack.getOrCreateTag().putInt(STORED, stored + moved);
            level.playSound(null, player.blockPosition(), moved > 0 ? SoundEvents.BOTTLE_FILL : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Starts again from zero: taking points away one level at a time loses some to rounding. */
    private static void take(Player player, int points) {
        int left = points(player) - points;
        player.giveExperienceLevels(-player.experienceLevel - 1);
        player.experienceProgress = 0.0F;
        player.totalExperience = 0;
        player.giveExperiencePoints(left);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stored(stack) == CAPACITY || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.repalamod.flask", stored(stack), CAPACITY).withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
