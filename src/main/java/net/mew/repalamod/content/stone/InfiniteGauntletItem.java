package net.mew.repalamod.content.stone;

import net.mew.repalamod.content.legendary.GauntletItem;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Holds the six legendary stones. Each keeps its own rest, half as long as alone. */
public class InfiniteGauntletItem extends GauntletItem {
    static final LegendaryStoneItem.Power[] STONES = {LegendaryStoneItem.Power.CHAOS, LegendaryStoneItem.Power.FORTUNE, LegendaryStoneItem.Power.TELEPORTATION,
            LegendaryStoneItem.Power.JOBS, LegendaryStoneItem.Power.POWER, LegendaryStoneItem.Power.INVISIBILITY};
    private static final String CHOSEN = "Stone", READY = "Ready";

    public InfiniteGauntletItem(Properties properties, double damage) {
        super(properties, damage);
    }

    private static int chosen(ItemStack stack) {
        return stack.hasTag() ? Math.floorMod(stack.getTag().getInt(CHOSEN), STONES.length) : 0;
    }

    private static Component name(LegendaryStoneItem.Power power) {
        return Component.translatable("item.repalamod.legendary_stone_of_" + power.name().toLowerCase(Locale.ROOT));
    }

    /** Sneaking: the next stone. Otherwise its power. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Profiles.of(level).is(Toggle.LEGENDARY_STONES)) return super.use(level, player, hand);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        CompoundTag tag = stack.getOrCreateTag();
        if (player.isShiftKeyDown()) {
            tag.putInt(CHOSEN, (chosen(stack) + 1) % STONES.length);
            player.displayClientMessage(name(STONES[chosen(stack)]).copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResultHolder.consume(stack);
        }
        LegendaryStoneItem.Power power = STONES[chosen(stack)];
        long now = level.getGameTime(), ready = tag.getLong(READY + power.name());
        // a clock set back must not lock a stone for ever
        if (ready > now && ready - now <= power.cooldownSeconds * 10L) {
            player.displayClientMessage(Component.translatable("message.repalamod.gauntlet.rest", (ready - now + 19) / 20).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!power.use(serverPlayer, stack)) return InteractionResultHolder.fail(stack);
        tag.putLong(READY + power.name(), now + power.cooldownSeconds * 10L);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        for (int i = 0; i < STONES.length; i++) {
            lines.add(Component.literal(i == chosen(stack) ? "▶ " : "  ").append(name(STONES[i])).withStyle(i == chosen(stack) ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
        }
    }
}
