package net.mew.repalamod.content.consumable;

import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/** Eaten: much experience in the jobs of its colour. */
public class CandyItem extends Item {
    private static final int XP = 1000, WITHOUT_JOBS = 300;
    private final Supplier<List<Job>> jobs;

    public CandyItem(Properties properties, Supplier<List<Job>> jobs) {
        super(properties.food(new FoodProperties.Builder().nutrition(2).saturationMod(0.3F).alwaysEat().fast().build()));
        this.jobs = jobs;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            if (Profiles.server().is(Toggle.JOBS)) for (Job job : jobs.get()) Jobs.give(player, job, XP);
            else player.giveExperiencePoints(WITHOUT_JOBS);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    /** Unwrapped by a right click. There is not always a candy inside. */
    public static class Wrapped extends Item {
        private static final float FULL = 0.5F, RAINBOW = 0.1F;

        public Wrapped(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (level.random.nextFloat() < FULL) {
                List<Item> colors = List.of(ModItems.BLUE_CANDY.get(), ModItems.GREEN_CANDY.get(), ModItems.PURPLE_CANDY.get(), ModItems.YELLOW_CANDY.get());
                ItemStack candy = new ItemStack(level.random.nextFloat() < RAINBOW ? ModItems.RAINBOW_CANDY.get() : colors.get(level.random.nextInt(colors.size())));
                player.displayClientMessage(Component.translatable("message.repalamod.candy", candy.getHoverName()).withStyle(ChatFormatting.GREEN), true);
                if (!player.getInventory().add(candy)) player.drop(candy, false);
            } else player.displayClientMessage(Component.translatable("message.repalamod.candy.empty").withStyle(ChatFormatting.RED), true);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }
    }
}
