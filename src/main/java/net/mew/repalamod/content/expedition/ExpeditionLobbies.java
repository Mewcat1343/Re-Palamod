package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.dungeon.DungeonStructure;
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
        Site site = ExpeditionGateBlock.site(player.level().getBlockState(gate), gate);
        if (site == null) {
            if (player.isCreative()) DungeonStructure.raise(player.serverLevel(), gate.below(), player.getRandom());
            else refuse(player, "message.repalamod.expedition.nowhere");
            return;
        }
        if (Expeditions.at(player.level(), gate) != null) return;
        Hall hall = site.first();
        if (!hall.stands(player.level())) {
            // an entrance of a former version, on its steps, or a ruin: the dungeon rises again
            boolean ruin = player.level().getBlockState(hall.floor()).is(RoomTheme.of(hall.kind()).light());
            Site.of(ruin ? hall.floor() : gate.below(hall.size()), hall.kind(), hall.size(), site.halls().size()).build(player.serverLevel());
            refuse(player, "message.repalamod.expedition.rises");
            return;
        }
        GlobalPos place = GlobalPos.of(player.level().dimension(), gate.immutable());
        Lobby lobby = LOBBIES.computeIfAbsent(place, key -> open(hall));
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

    private static Lobby open(Hall hall) {
        Lobby lobby = new Lobby();
        lobby.dungeon = hall.kind();
        lobby.difficulty = Profiles.server().is(Toggle.GRADUAL_DUNGEONS) ? hall.size() : ExpeditionRun.PLAIN;
        return lobby;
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
            ExpeditionNetwork.send(player, new ExpeditionNetwork.Lobby(place.pos(), names, ready, i, BossKind.GUARDIANS.indexOf(lobby.dungeon), lobby.difficulty, lobby.closed, Expeditions.best(player)));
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
        Site site = ExpeditionGateBlock.site(leader.level().getBlockState(place.pos()), place.pos());
        if (site == null || Expeditions.at(leader.level(), place.pos()) != null) return;
        List<ServerPlayer> team = players(leader.server, lobby);
        if (!leader.isCreative() && !pay(leader, key(lobby.dungeon))) {
            leader.displayClientMessage(Component.translatable("message.repalamod.expedition.key", new ItemStack(key(lobby.dungeon)).getHoverName()).withStyle(ChatFormatting.RED), true);
            leader.playNotifySound(ModSounds.DUNGEON_ERROR.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            return;
        }
        LOBBIES.remove(place);
        for (ServerPlayer player : team) shut(player, place.pos());
        Expeditions.start(team, leader.serverLevel(), site, lobby.difficulty);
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
