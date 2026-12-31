package net.mew.repalamod.content.travel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.expedition.ExpeditionWorld;
import net.mew.repalamod.content.corruption.CorruptedLand;
import net.mew.repalamod.content.mining.MiningWorld;
import net.mew.repalamod.content.travel.Travel.Place;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** /home, /sethome, /delhome, /homes, /spawn, /tpa, /tpahere, /tpaccept and /tpdeny. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class TravelCommands {
    public static final int MAX_HOMES = 3;
    private static final int ASK_SECONDS = 60;
    private static final String HOMES = "repalamodHomes", DEFAULT = "home";

    /** {@code here}: the one who is asked travels. */
    private record Request(boolean here, long until) {}

    /** For each player, who asked. */
    private static final Map<UUID, Map<UUID, Request>> REQUESTS = new HashMap<>();
    private static final SuggestionProvider<CommandSourceStack> NAMES = (context, builder) ->
            context.getSource().getPlayer() == null ? builder.buildFuture() : SharedSuggestionProvider.suggest(homes(context.getSource().getPlayer()).getAllKeys(), builder);

    private TravelCommands() {}

    private static boolean on() {
        return Profiles.server().is(Toggle.TRAVEL);
    }

    private interface Order {
        boolean run(ServerPlayer player, String name);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        home(dispatcher, "home", TravelCommands::home);
        home(dispatcher, "sethome", TravelCommands::setHome);
        home(dispatcher, "delhome", TravelCommands::forget);
        dispatcher.register(Commands.literal("homes").requires(source -> on()).executes(context -> list(context.getSource().getPlayerOrException())));
        dispatcher.register(Commands.literal("spawn").requires(source -> on()).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            return Travel.start(player, () -> Place.spawn(player)) ? 1 : 0;
        }));
        ask(dispatcher, "tpa", false);
        ask(dispatcher, "tpahere", true);
        answer(dispatcher, "tpaccept", true);
        answer(dispatcher, "tpdeny", false);
    }

    private static void home(CommandDispatcher<CommandSourceStack> dispatcher, String command, Order order) {
        dispatcher.register(Commands.literal(command).requires(source -> on()).executes(context -> order.run(context.getSource().getPlayerOrException(), DEFAULT) ? 1 : 0)
                .then(Commands.argument("name", StringArgumentType.word()).suggests(NAMES)
                        .executes(context -> order.run(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "name").toLowerCase(Locale.ROOT)) ? 1 : 0)));
    }

    private static void ask(CommandDispatcher<CommandSourceStack> dispatcher, String command, boolean here) {
        dispatcher.register(Commands.literal(command).requires(source -> on())
                .then(Commands.argument("player", EntityArgument.player()).executes(context -> request(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player"), here) ? 1 : 0)));
    }

    private static void answer(CommandDispatcher<CommandSourceStack> dispatcher, String command, boolean yes) {
        dispatcher.register(Commands.literal(command).requires(source -> on()).executes(context -> reply(context, null, yes))
                .then(Commands.argument("player", EntityArgument.player()).executes(context -> reply(context, EntityArgument.getPlayer(context, "player"), yes))));
    }

    // --- Homes ---------------------------------------------------------------------------------------------------------

    private static CompoundTag homes(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(HOMES);
    }

    private static void save(Player player, CompoundTag homes) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(HOMES, homes);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    static boolean setHome(ServerPlayer player, String name) {
        // the mining world may be made anew, the rooms of an expedition vanish
        if (ExpeditionWorld.is(player.level()) || MiningWorld.is(player.level()) || CorruptedLand.is(player.level())) {
            Travel.say(player, false, "travel.repalamod.not_here");
            return false;
        }
        CompoundTag homes = homes(player);
        if (!homes.contains(name) && homes.size() >= MAX_HOMES) {
            Travel.say(player, false, "travel.repalamod.too_many", MAX_HOMES);
            return false;
        }
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, GlobalPos.of(player.level().dimension(), player.blockPosition())).result().ifPresent(tag -> homes.put(name, tag));
        save(player, homes);
        Travel.say(player, true, "travel.repalamod.home_set", name);
        return true;
    }

    static boolean home(ServerPlayer player, String name) {
        CompoundTag homes = homes(player);
        if (!homes.contains(name)) {
            Travel.say(player, false, "travel.repalamod.no_home", name);
            return false;
        }
        GlobalPos pos = GlobalPos.CODEC.parse(NbtOps.INSTANCE, homes.get(name)).result().orElse(null);
        return Travel.start(player, () -> Place.at(player, pos));
    }

    static boolean forget(ServerPlayer player, String name) {
        CompoundTag homes = homes(player);
        if (!homes.contains(name)) {
            Travel.say(player, false, "travel.repalamod.no_home", name);
            return false;
        }
        homes.remove(name);
        save(player, homes);
        Travel.say(player, true, "travel.repalamod.home_gone", name);
        return true;
    }

    private static int list(ServerPlayer player) {
        CompoundTag homes = homes(player);
        MutableComponent line = Component.translatable("travel.repalamod.homes", homes.size(), MAX_HOMES).withStyle(ChatFormatting.GOLD);
        for (String name : homes.getAllKeys()) line.append(" ").append(button(Component.literal(name), "/home " + name, ChatFormatting.GREEN));
        player.sendSystemMessage(line);
        return homes.size();
    }

    // --- One player to another -----------------------------------------------------------------------------------------

    private static MutableComponent button(MutableComponent text, String command, ChatFormatting color) {
        return Component.literal("[").append(text).append("]").withStyle(style -> style.withColor(color).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    static boolean request(ServerPlayer from, ServerPlayer to, boolean here) {
        if (from == to) {
            Travel.say(from, false, "travel.repalamod.self");
            return false;
        }
        if (!here && !Travel.mayLeave(from)) return false;
        Map<UUID, Request> asked = REQUESTS.computeIfAbsent(to.getUUID(), id -> new LinkedHashMap<>());
        asked.remove(from.getUUID()); // so that the newest is the last
        asked.put(from.getUUID(), new Request(here, to.server.getTickCount() + ASK_SECONDS * 20L));
        String name = from.getGameProfile().getName();
        to.sendSystemMessage(Component.translatable(here ? "travel.repalamod.asks_here" : "travel.repalamod.asks", from.getDisplayName()).withStyle(ChatFormatting.GOLD)
                .append(" ").append(button(Component.translatable("travel.repalamod.yes"), "/tpaccept " + name, ChatFormatting.GREEN))
                .append(" ").append(button(Component.translatable("travel.repalamod.no"), "/tpdeny " + name, ChatFormatting.RED)));
        Travel.say(from, true, "travel.repalamod.asked", to.getDisplayName(), ASK_SECONDS);
        return true;
    }

    private static int reply(CommandContext<CommandSourceStack> context, @Nullable ServerPlayer from, boolean yes) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return reply(context.getSource().getPlayerOrException(), from, yes) ? 1 : 0;
    }

    /** Without a name, the last one who asked. */
    static boolean reply(ServerPlayer player, @Nullable ServerPlayer from, boolean yes) {
        Map<UUID, Request> asked = REQUESTS.getOrDefault(player.getUUID(), new LinkedHashMap<>());
        asked.entrySet().removeIf(entry -> player.server.getPlayerList().getPlayer(entry.getKey()) == null || entry.getValue().until < player.server.getTickCount());
        if (from == null) {
            for (UUID id : asked.keySet()) from = player.server.getPlayerList().getPlayer(id);
        }
        Request request = from == null ? null : asked.remove(from.getUUID());
        if (request == null) {
            Travel.say(player, false, "travel.repalamod.nobody");
            return false;
        }
        if (!yes) {
            Travel.say(from, false, "travel.repalamod.refused", player.getDisplayName());
            Travel.say(player, true, "travel.repalamod.refusal", from.getDisplayName());
            return true;
        }
        ServerPlayer asker = from, traveller = request.here ? player : asker, host = request.here ? asker : player;
        if (!Travel.start(traveller, () -> beside(host))) return false;
        if (traveller != player) Travel.say(player, true, "travel.repalamod.accepted", asker.getDisplayName());
        return true;
    }

    @Nullable
    private static Place beside(ServerPlayer host) {
        if (host.hasDisconnected() || !host.isAlive() || Combat.fights(host) || ExpeditionWorld.is(host.level())) return null;
        return new Place(host.serverLevel(), host.position(), host.getYRot());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        REQUESTS.clear();
    }
}
