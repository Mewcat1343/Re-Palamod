package net.mew.repalamod.content.economy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.economy.Economy.Answer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/** /money, /pay, /sell and /baltop. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class EconomyCommands {
    private static final int TOP = 10;

    private EconomyCommands() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("money").requires(source -> Economy.on())
                .executes(context -> balance(context.getSource(), context.getSource().getPlayerOrException()))
                .then(Commands.literal("give").requires(source -> source.hasPermission(2)).then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("amount", LongArgumentType.longArg(-Economy.MAX_MONEY, Economy.MAX_MONEY)).executes(context -> {
                    ServerPlayer player = EntityArgument.getPlayer(context, "player");
                    Economy economy = Economy.of(context.getSource().getServer());
                    economy.change(player, Math.max(-economy.money(player), LongArgumentType.getLong(context, "amount")));
                    return balance(context.getSource(), player);
                }))))
                .then(Commands.argument("player", EntityArgument.player()).executes(context -> balance(context.getSource(), EntityArgument.getPlayer(context, "player")))));
        dispatcher.register(Commands.literal("pay").requires(source -> Economy.on())
                .then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("amount", LongArgumentType.longArg(1, Economy.MAX_MONEY)).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    return show(player, Economy.of(player.server).pay(player, EntityArgument.getPlayer(context, "player"), LongArgumentType.getLong(context, "amount")));
                }))));
        dispatcher.register(Commands.literal("sell").requires(source -> Economy.on())
                .then(Commands.argument("price", LongArgumentType.longArg(1, Economy.MAX_PRICE)).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    return show(player, Economy.of(player.server).list(player, LongArgumentType.getLong(context, "price")));
                })));
        dispatcher.register(Commands.literal("baltop").requires(source -> Economy.on()).executes(context -> {
            int place = 0;
            for (Map.Entry<String, Long> rich : Economy.of(context.getSource().getServer()).richest(TOP)) {
                context.getSource().sendSystemMessage(Component.literal(++place + ". " + rich.getKey() + " ").withStyle(ChatFormatting.GOLD).append(Economy.text(rich.getValue()).withStyle(ChatFormatting.GREEN)));
            }
            return place;
        }));
    }

    private static int balance(CommandSourceStack source, ServerPlayer player) {
        long money = Economy.of(source.getServer()).money(player);
        source.sendSystemMessage(Component.translatable("economy.repalamod.balance", player.getDisplayName(), Economy.text(money).withStyle(ChatFormatting.GREEN)));
        return (int) Math.min(Integer.MAX_VALUE, money);
    }

    private static int show(ServerPlayer player, Answer answer) {
        player.sendSystemMessage(answer.message());
        return answer.ok() ? 1 : 0;
    }
}
