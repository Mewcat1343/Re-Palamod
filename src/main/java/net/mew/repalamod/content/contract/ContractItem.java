package net.mew.repalamod.content.contract;

import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The mission written on a scroll. Kept in the inventory it counts by itself; once done, a right click pays it. */
public class ContractItem extends Item {
    private static final String KIND = "Contract", DONE = "Done";

    public ContractItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Contract contract) {
        ItemStack stack = new ItemStack(ModItems.SCROLL.get());
        stack.getOrCreateTag().putString(KIND, contract.id());
        return stack;
    }

    public static Contract contract(ItemStack stack) {
        return Contract.byId(stack.hasTag() ? stack.getTag().getString(KIND) : "");
    }

    public static int done(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(DONE) : 0;
    }

    static void setDone(ItemStack stack, int done) {
        stack.getOrCreateTag().putInt(DONE, done);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Contract contract = contract(stack);
        if (done(stack) < contract.goal || !Profiles.of(level).is(Toggle.CONTRACTS)) return InteractionResultHolder.fail(stack);
        if (!(player instanceof ServerPlayer worker)) return InteractionResultHolder.success(stack);
        stack.shrink(1);
        Gadgets.open(worker, "gameplay/contract");
        Milestones.reach(worker, "contract");
        Economy.reward(worker, 500);
        SeasonPass.earn(worker, 20);
        Jobs.give(worker, contract.job, Contract.JOB_EXPERIENCE);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return done(stack) >= contract(stack).goal;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return done(stack) > 0 && done(stack) < contract(stack).goal;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * done(stack) / contract(stack).goal);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return contract(stack).job.color & 0xFFFFFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        Contract contract = contract(stack);
        lines.add(Component.translatable("contract.repalamod." + contract.id(), contract.goal).withStyle(ChatFormatting.GOLD));
        boolean finished = done(stack) >= contract.goal;
        lines.add(finished ? Component.translatable("tooltip.repalamod.contract.done").withStyle(ChatFormatting.GREEN)
                : Component.translatable("tooltip.repalamod.contract", done(stack), contract.goal).withStyle(ChatFormatting.GRAY));
    }

    /** The blank parchment: a right click draws a mission. */
    public static class Parchment extends Item {
        public Parchment(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!Profiles.of(level).is(Toggle.CONTRACTS)) return InteractionResultHolder.fail(stack);
            player.playSound(SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F);
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            var all = java.util.stream.Stream.of(Contract.values()).filter(Contract::possible).toList();
            ItemStack scroll = of(all.get(player.getRandom().nextInt(all.size())));
            if (!player.getAbilities().instabuild) stack.shrink(1);
            if (stack.isEmpty()) return InteractionResultHolder.consume(scroll);
            if (!player.getInventory().add(scroll)) player.drop(scroll, false);
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.repalamod.parchment.info").withStyle(ChatFormatting.GRAY));
        }
    }
}
