package net.mew.repalamod.content.faction;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Faction.Rank;
import net.mew.repalamod.content.faction.Factions.Answer;
import net.mew.repalamod.content.travel.Travel;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;

/** The command "/f". Each branch asks {@link Factions} and shows its answer. */
public final class FactionCommand {
    static final Set<UUID> IN_FACTION_CHAT = new HashSet<>();
    private static final int MAP_X = 8, MAP_Z = 4, LIST = 10;
    private static final List<String> HELP = List.of("create", "invite", "join", "leave", "kick", "promote", "demote", "leader", "claim", "unclaim", "map", "sethome", "home", "ally", "neutral", "info", "top", "chat", "chest", "deposit", "withdraw", "disband");

    private static final SuggestionProvider<CommandSourceStack> FACTIONS = (context, builder) ->
            SharedSuggestionProvider.suggest(Factions.of(context.getSource().getServer()).all().stream().map(faction -> faction.name), builder);
    private static final SuggestionProvider<CommandSourceStack> MEMBERS = (context, builder) -> {
        Factions factions = Factions.of(context.getSource().getServer());
        Faction own = context.getSource().getPlayer() == null ? null : factions.of(context.getSource().getPlayer());
        return own == null ? builder.buildFuture() : SharedSuggestionProvider.suggest(own.members.keySet().stream().map(factions::nameOf), builder);
    };

    private FactionCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> f = Commands.literal("f").requires(source -> FactionEvents.on()).executes(FactionCommand::help);
        f.then(Commands.literal("help").executes(FactionCommand::help));
        f.then(named("create", null, Factions::create));
        f.then(simple("disband", Factions::disband));
        f.then(simple("leave", Factions::leave));
        f.then(simple("claim", (factions, player) -> factions.claim(player, Claim.of(player.level(), player.blockPosition()))));
        f.then(simple("unclaim", (factions, player) -> factions.unclaim(player, Claim.of(player.level(), player.blockPosition()))));
        f.then(simple("sethome", Factions::setHome));
        f.then(simple("chest", Factions::openChest));
        f.then(bank("deposit", 1));
        f.then(bank("withdraw", -1));
        f.then(named("join", FACTIONS, Factions::apply));
        f.then(named("ally", FACTIONS, Factions::ally));
        f.then(named("neutral", FACTIONS, Factions::neutral));
        f.then(named("kick", MEMBERS, Factions::kick));
        f.then(named("promote", MEMBERS, (factions, player, name) -> factions.rank(player, name, Rank.OFFICER)));
        f.then(named("demote", MEMBERS, (factions, player, name) -> factions.rank(player, name, Rank.MEMBER)));
        f.then(named("leader", MEMBERS, (factions, player, name) -> factions.rank(player, name, Rank.LEADER)));
        f.then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(FactionCommand::invite)));
        f.then(Commands.literal("home").executes(FactionCommand::home));
        f.then(Commands.literal("map").executes(FactionCommand::map));
        f.then(Commands.literal("top").executes(FactionCommand::top));
        f.then(Commands.literal("chat").executes(FactionCommand::chat));
        f.then(Commands.literal("info").executes(context -> info(context, Factions.of(context.getSource().getServer()).of(context.getSource().getPlayerOrException())))
                .then(Commands.argument("name", StringArgumentType.word()).suggests(FACTIONS)
                        .executes(context -> info(context, Factions.of(context.getSource().getServer()).byName(StringArgumentType.getString(context, "name"))))));
        dispatcher.register(f);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> bank(String word, int sign) {
        return Commands.literal(word).then(Commands.argument("amount", LongArgumentType.longArg(1, 1_000_000_000L)).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            return show(player, Factions.of(player.server).bank(player, sign * LongArgumentType.getLong(context, "amount")));
        }));
    }

    @FunctionalInterface
    private interface NamedAction {
        Answer run(Factions factions, ServerPlayer player, String name);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> simple(String word, BiFunction<Factions, ServerPlayer, Answer> action) {
        return Commands.literal(word).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            return show(player, action.apply(Factions.of(player.server), player));
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> named(String word, @org.jetbrains.annotations.Nullable SuggestionProvider<CommandSourceStack> suggestions, NamedAction action) {
        var name = Commands.argument("name", StringArgumentType.word());
        if (suggestions != null) name.suggests(suggestions);
        return Commands.literal(word).then(name.executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            return show(player, action.run(Factions.of(player.server), player, StringArgumentType.getString(context, "name")));
        }));
    }

    private static int show(ServerPlayer player, Answer answer) {
        player.sendSystemMessage(answer.message());
        return answer.ok() ? 1 : 0;
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSystemMessage(Component.translatable("faction.repalamod.help").withStyle(ChatFormatting.GOLD));
        for (String word : HELP) {
            context.getSource().sendSystemMessage(Component.literal("/f " + word + " ").withStyle(style -> style.withColor(ChatFormatting.YELLOW).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/f " + word + " ")))
                    .append(Component.translatable("faction.repalamod.help." + word).withStyle(ChatFormatting.GRAY)));
        }
        return HELP.size();
    }

    private static int invite(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException(), guest = EntityArgument.getPlayer(context, "player");
        return show(player, invite(player, guest));
    }

    /** The guest gets a line to click on. */
    static Answer invite(ServerPlayer player, ServerPlayer guest) {
        Factions factions = Factions.of(player.server);
        Answer answer = factions.invite(player, guest);
        if (answer.ok()) {
            String name = factions.of(player).name;
            guest.sendSystemMessage(Component.translatable("faction.repalamod.invitation", name).withStyle(style -> style.withColor(ChatFormatting.GOLD).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/f join " + name))));
        }
        return answer;
    }

    /** Five seconds without moving or being hurt. */
    private static int home(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Faction faction = Factions.of(player.server).of(player);
        if (faction == null || faction.home == null) {
            player.sendSystemMessage(Component.translatable("faction.repalamod." + (faction == null ? "no_faction" : "no_home")).withStyle(ChatFormatting.RED));
            return 0;
        }
        return Travel.start(player, Travel.SECONDS * 20 - 10 * Village.PORTAL.gain * faction.village(Village.PORTAL), () -> Factions.of(player.server).of(player) == faction ? Travel.Place.at(player, faction.home) : null) ? 1 : 0;
    }

    private static int map(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Factions factions = Factions.of(player.server);
        Faction own = factions.of(player);
        Claim here = Claim.of(player.level(), player.blockPosition());
        Set<Faction> seen = new java.util.LinkedHashSet<>();
        for (int z = -MAP_Z; z <= MAP_Z; z++) {
            MutableComponent line = Component.empty();
            for (int x = -MAP_X; x <= MAP_X; x++) {
                Faction owner = factions.at(here.offset(x, z));
                if (owner != null) seen.add(owner);
                line.append(Component.literal(x == 0 && z == 0 ? "\u2b1b" : owner == null ? "\u2591" : "\u2588").withStyle(x == 0 && z == 0 ? ChatFormatting.WHITE : color(factions, own, owner)));
            }
            player.sendSystemMessage(line);
        }
        MutableComponent legend = Component.translatable("faction.repalamod.map").withStyle(ChatFormatting.GRAY);
        for (Faction faction : seen) legend.append(Component.literal(" " + faction.name).withStyle(color(factions, own, faction)));
        player.sendSystemMessage(legend);
        return 1;
    }

    private static ChatFormatting color(Factions factions, @org.jetbrains.annotations.Nullable Faction own, @org.jetbrains.annotations.Nullable Faction owner) {
        if (owner == null) return ChatFormatting.DARK_GRAY;
        return owner == own ? ChatFormatting.GREEN : own != null && factions.allied(own, owner) ? ChatFormatting.AQUA : ChatFormatting.RED;
    }

    private static int info(CommandContext<CommandSourceStack> context, @org.jetbrains.annotations.Nullable Faction faction) {
        Factions factions = Factions.of(context.getSource().getServer());
        if (faction == null) {
            context.getSource().sendSystemMessage(Component.translatable("faction.repalamod.no_such").withStyle(ChatFormatting.RED));
            return 0;
        }
        context.getSource().sendSystemMessage(Component.literal(faction.name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        context.getSource().sendSystemMessage(Component.translatable("faction.repalamod.info", String.format(Locale.ROOT, "%.1f", factions.power(faction)), faction.claims.size(), faction.members.size()).append(Component.translatable("faction.repalamod.level", faction.level())).withStyle(ChatFormatting.GRAY));
        MutableComponent members = Component.empty();
        faction.members.forEach((id, rank) -> members.append(Component.literal((rank == Rank.LEADER ? "** " : rank == Rank.OFFICER ? "* " : "") + factions.nameOf(id) + "  ")
                .withStyle(context.getSource().getServer().getPlayerList().getPlayer(id) == null ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN)));
        context.getSource().sendSystemMessage(members);
        List<String> allies = factions.all().stream().filter(other -> other != faction && factions.allied(faction, other)).map(other -> other.name).toList();
        if (!allies.isEmpty()) context.getSource().sendSystemMessage(Component.translatable("faction.repalamod.allies", String.join(", ", allies)).withStyle(ChatFormatting.AQUA));
        return 1;
    }

    private static int top(CommandContext<CommandSourceStack> context) {
        Factions factions = Factions.of(context.getSource().getServer());
        int place = 0;
        for (Faction faction : factions.strongest()) {
            if (++place > LIST) break;
            context.getSource().sendSystemMessage(Component.literal(place + ". " + faction.name + " ").withStyle(ChatFormatting.GOLD)
                    .append(Component.translatable("faction.repalamod.info", String.format(Locale.ROOT, "%.1f", factions.power(faction)), faction.claims.size(), faction.members.size()).withStyle(ChatFormatting.GRAY)));
        }
        if (place == 0) context.getSource().sendSystemMessage(Component.translatable("faction.repalamod.none").withStyle(ChatFormatting.GRAY));
        return place;
    }

    private static int chat(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (Factions.of(player.server).of(player) == null) {
            player.sendSystemMessage(Component.translatable("faction.repalamod.no_faction").withStyle(ChatFormatting.RED));
            return 0;
        }
        boolean on = IN_FACTION_CHAT.add(player.getUUID());
        if (!on) IN_FACTION_CHAT.remove(player.getUUID());
        player.sendSystemMessage(Factions.message(on ? "chat_on" : "chat_off"));
        return 1;
    }
}
