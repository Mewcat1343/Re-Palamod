package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.LobbyClick;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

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
        private BossKind dungeon = BossKind.NIMBRIA;
        private int difficulty = 1;
        /** Decided by the gate, not by the leader. */
        private boolean oneDungeon, oneSize;
        private boolean closed;
    }

    private static final Map<GlobalPos, Lobby> LOBBIES = new HashMap<>();

    private ExpeditionLobbies() {}

    static void clear() {
        LOBBIES.clear();
    }

    /** The key that pays for a dungeon. */
    public static Item key(BossKind dungeon) {
        return switch (dungeon) {
            case MANELIOS -> ModItems.MANELIOS_KEY.get();
            case NIMBRIA -> ModItems.NIMBRIA_KEY.get();
            case TALIKUS -> ModItems.TALIKUS_KEY.get();
            case VITALYS -> ModItems.VITALYS_KEY.get();
            case VORAGOS -> ModItems.VORAGOS_KEY.get();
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
        Lobby lobby = LOBBIES.computeIfAbsent(place, key -> open(player.level().getBlockState(gate)));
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

    private static Lobby open(BlockState gate) {
        Lobby lobby = new Lobby();
        BossKind dungeon = ExpeditionGateBlock.dungeon(gate);
        int size = ExpeditionGateBlock.size(gate);
        lobby.oneDungeon = dungeon != null;
        if (dungeon != null) lobby.dungeon = dungeon;
        lobby.oneSize = size > 0 || !Profiles.server().is(Toggle.GRADUAL_DUNGEONS);
        lobby.difficulty = Profiles.server().is(Toggle.GRADUAL_DUNGEONS) ? Math.max(1, size) : ExpeditionRun.PLAIN;
        return lobby;
    }

    /** An entrance found in the world is open to all; elsewhere a size must be won before the next. */
    private static int unlocked(ServerPlayer leader, Lobby lobby) {
        return lobby.oneSize ? ExpeditionRun.DIFFICULTIES : Expeditions.unlocked(leader, lobby.dungeon);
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
        int[] ready = players.stream().mapToInt(player -> (DungeonGear.protects(player) ? 1 : 0) + (DungeonGear.hasBag(player) ? 2 : 0)).toArray();
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            ExpeditionNetwork.send(player, new ExpeditionNetwork.Lobby(place.pos(), names, ready, i, BossKind.GUARDIANS.indexOf(lobby.dungeon), lobby.difficulty, (lobby.oneDungeon ? 0 : 1) + (lobby.oneSize ? 0 : 2), lobby.closed,
                    unlocked(players.get(0), lobby), Expeditions.best(player)));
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
        ExpeditionNetwork.send(player, ExpeditionNetwork.Lobby.none(gate));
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
            case DUNGEON -> {
                if (!leader || lobby.oneDungeon || value < 0 || value >= BossKind.GUARDIANS.size()) return;
                lobby.dungeon = BossKind.GUARDIANS.get(value);
                if (!lobby.oneSize) lobby.difficulty = Math.min(lobby.difficulty, unlocked(player, lobby));
            }
            case DIFFICULTY -> {
                if (leader && !lobby.oneSize && value >= 1 && value <= unlocked(player, lobby)) lobby.difficulty = value;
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
        // the size may come from a former, better leader
        int difficulty = Math.min(lobby.difficulty, unlocked(leader, lobby));
        List<ServerPlayer> team = players(leader.server, lobby);
        if (!leader.isCreative() && !pay(leader, key(lobby.dungeon))) {
            leader.displayClientMessage(Component.translatable("message.repalamod.expedition.key", new ItemStack(key(lobby.dungeon)).getHoverName()).withStyle(ChatFormatting.RED), true);
            leader.playNotifySound(ModSounds.DUNGEON_ERROR.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            return;
        }
        LOBBIES.remove(place);
        for (ServerPlayer player : team) shut(player, place.pos());
        Expeditions.start(team, lobby.dungeon, difficulty);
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
