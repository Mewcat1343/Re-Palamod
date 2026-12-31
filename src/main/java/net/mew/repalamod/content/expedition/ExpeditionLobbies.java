package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.expedition.ExpeditionNetwork.LobbyClick;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The teams that gather in front of the gates. Being in one is having its screen open. */
public final class ExpeditionLobbies {
    public static final int MAX_TEAM = 4;
    private static final double REACH = 10;

    private static final class Lobby {
        private final List<UUID> members = new ArrayList<>();
        private int difficulty = 1;
        private boolean closed;
    }

    private static final Map<GlobalPos, Lobby> LOBBIES = new HashMap<>();

    private ExpeditionLobbies() {}

    static void clear() {
        LOBBIES.clear();
    }

    /** The metal of the key that pays for a difficulty. */
    public static Item key(int difficulty) {
        return switch (difficulty) {
            case 1 -> ModItems.AMETHYST_KEY.get();
            case 2 -> ModItems.TITANE_KEY.get();
            case 3 -> ModItems.PALADIUM_KEY.get();
            default -> ModItems.ENDIUM_KEY.get();
        };
    }

    public static void join(ServerPlayer player, BlockPos gate) {
        if (!Profiles.server().is(Toggle.EXPEDITIONS)) {
            refuse(player, "message.repalamod.disabled");
            return;
        }
        if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
            refuse(player, "message.repalamod.boss.peaceful");
            return;
        }
        GlobalPos place = GlobalPos.of(player.level().dimension(), gate.immutable());
        Lobby lobby = LOBBIES.computeIfAbsent(place, key -> new Lobby());
        if (!lobby.members.contains(player.getUUID())) {
            if (lobby.closed) {
                refuse(player, "message.repalamod.expedition.closed");
                return;
            }
            if (lobby.members.size() >= MAX_TEAM) {
                refuse(player, "message.repalamod.expedition.full");
                return;
            }
            lobby.members.add(player.getUUID());
        }
        show(player.server, place, lobby);
    }

    private static void refuse(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
    }

    private static List<ServerPlayer> players(MinecraftServer server, Lobby lobby) {
        List<ServerPlayer> players = new ArrayList<>();
        for (UUID id : lobby.members) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) players.add(player);
        }
        return players;
    }

    private static void show(MinecraftServer server, GlobalPos place, Lobby lobby) {
        List<ServerPlayer> players = players(server, lobby);
        List<String> names = players.stream().map(player -> player.getGameProfile().getName()).toList();
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            ExpeditionNetwork.send(player, new ExpeditionNetwork.Lobby(place.pos(), names, i, lobby.difficulty, lobby.closed, Expeditions.unlocked(players.get(0)), Expeditions.best(player)));
        }
    }

    /** Whoever walked away, left the game or lost the gate is no longer waiting. */
    static void tick(MinecraftServer server) {
        if (LOBBIES.isEmpty() || server.getTickCount() % 20 != 0) return;
        LOBBIES.entrySet().removeIf(entry -> {
            GlobalPos place = entry.getKey();
            Lobby lobby = entry.getValue();
            boolean changed = lobby.members.removeIf(id -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                boolean there = player != null && player.isAlive() && player.level().dimension().equals(place.dimension()) && player.distanceToSqr(place.pos().getCenter()) < REACH * REACH
                        && player.level().getBlockState(place.pos()).is(ModBlocks.EXPEDITION_GATE.get());
                if (!there && player != null) shut(player, place.pos());
                return !there;
            });
            if (changed) show(server, place, lobby);
            return lobby.members.isEmpty();
        });
    }

    private static void shut(ServerPlayer player, BlockPos gate) {
        ExpeditionNetwork.send(player, new ExpeditionNetwork.Lobby(gate, List.of(), 0, 0, false, 0, new int[0]));
    }

    /** From the client: only the first of the team decides, anyone may leave. */
    static void click(ServerPlayer player, LobbyClick message) {
        GlobalPos place = GlobalPos.of(player.level().dimension(), message.gate());
        Lobby lobby = LOBBIES.get(place);
        if (lobby == null || !lobby.members.contains(player.getUUID())) return;
        boolean leader = lobby.members.get(0).equals(player.getUUID());
        int value = message.value();
        switch (message.click()) {
            case LEAVE -> lobby.members.remove(player.getUUID());
            case CLOSED -> {
                if (leader) lobby.closed = !lobby.closed;
            }
            case DIFFICULTY -> {
                if (leader && value >= 1 && value <= Expeditions.unlocked(player)) lobby.difficulty = value;
            }
            case KICK -> {
                if (!leader || value < 1 || value >= lobby.members.size()) return;
                ServerPlayer out = player.server.getPlayerList().getPlayer(lobby.members.remove(value));
                if (out != null) shut(out, place.pos());
            }
            case START -> {
                if (leader) start(player, place, lobby);
                return;
            }
        }
        if (lobby.members.isEmpty()) LOBBIES.remove(place);
        else show(player.server, place, lobby);
    }

    private static void start(ServerPlayer leader, GlobalPos place, Lobby lobby) {
        // the difficulty may come from a former, better leader
        int difficulty = Math.min(lobby.difficulty, Expeditions.unlocked(leader));
        List<ServerPlayer> team = players(leader.server, lobby);
        if (!leader.isCreative() && team.stream().noneMatch(player -> pay(player, key(difficulty)))) {
            refuse(leader, "message.repalamod.expedition.key");
            return;
        }
        LOBBIES.remove(place);
        for (ServerPlayer player : team) shut(player, place.pos());
        Expeditions.start(team, difficulty);
    }

    /** One key from the pockets or from a keyring. */
    static boolean pay(ServerPlayer player, Item key) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(key)) {
                stack.shrink(1);
                return true;
            }
            if (stack.is(ModItems.KEYRING.get()) && !KeyringItem.take(stack, held -> held.is(key)).isEmpty()) return true;
        }
        return false;
    }
}
