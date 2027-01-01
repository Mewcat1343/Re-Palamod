package net.mew.repalamod.content.faction;

import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.mining.MiningWorld;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Faction.Rank;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.scores.PlayerTeam;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Every faction of the world, who is in it and what it owns. Each action checks its own rules and returns the message
 * to show; {@link Answer#ok} tells whether anything changed.
 */
public final class Factions extends SavedData {
    public static final double POWER_PER_PLAYER = 10.0D, POWER_LOST_BY_DEATH = 2.0D;
    public static final int MAX_MEMBERS = 20;
    private static final String FILE = "repalamod_factions";

    /** As many chunks more for each level after the first. */
    private static final double POWER_PER_LEVEL = 5;
    private static final long MOST_IN_BANK = 1_000_000_000L;

    public record Answer(boolean ok, Component message) {}

    private static final class Known {
        private String name = "?";
        private double power = Double.NaN;
    }

    private final MinecraftServer server;
    private final Map<UUID, Faction> factions = new LinkedHashMap<>();
    private final Map<UUID, Known> players = new HashMap<>();
    /** Both are computed from the factions. */
    private final Map<Claim, Faction> land = new HashMap<>();
    private final Map<UUID, Faction> memberships = new HashMap<>();

    private Factions(MinecraftServer server) {
        this.server = server;
    }

    public static Factions of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(tag -> load(server, tag), () -> new Factions(server), FILE);
    }

    // --- Reading ----------------------------------------------------------------------------------------------------

    public Collection<Faction> all() {
        return Collections.unmodifiableCollection(factions.values());
    }

    @Nullable
    public Faction of(Player player) {
        return memberships.get(player.getUUID());
    }

    @Nullable
    public Faction at(Claim claim) {
        return land.get(claim);
    }

    @Nullable
    public Faction byName(String name) {
        return factions.values().stream().filter(faction -> faction.name.equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public String nameOf(UUID player) {
        Known known = players.get(player);
        return known == null ? "?" : known.name;
    }

    public boolean allied(Faction a, Faction b) {
        return a == b || a.friends.contains(b.id) && b.friends.contains(a.id);
    }

    public boolean friendly(Player a, Player b) {
        Faction first = of(a), second = of(b);
        return first != null && second != null && allied(first, second);
    }

    public static double maxPower() {
        return POWER_PER_PLAYER * Profiles.server().get(Rate.FACTION_POWER);
    }

    public double power(UUID player) {
        Known known = players.get(player);
        return known == null || Double.isNaN(known.power) ? maxPower() : Math.min(known.power, maxPower());
    }

    public double power(Faction faction) {
        return faction.members.keySet().stream().mapToDouble(member -> power(member)).sum() + POWER_PER_LEVEL * (faction.level() - 1) + faction.village(Village.WATCHTOWER) * Village.WATCHTOWER.gain;
    }

    public List<Faction> strongest() {
        List<Faction> sorted = new ArrayList<>(factions.values());
        sorted.sort(Comparator.comparingDouble((Faction faction) -> power(faction)).reversed());
        return sorted;
    }

    // --- Players ----------------------------------------------------------------------------------------------------

    public void meet(Player player) {
        known(player.getUUID()).name = player.getGameProfile().getName();
        Faction faction = of(player);
        if (faction != null) joinTeam(faction, player.getGameProfile().getName());
        setDirty();
    }

    private Known known(UUID player) {
        return players.computeIfAbsent(player, id -> new Known());
    }

    public void changePower(UUID player, double change) {
        double before = power(player);
        known(player).power = Math.max(0.0D, Math.min(maxPower(), before + change));
        setDirty();
    }

    // --- Members ----------------------------------------------------------------------------------------------------

    public Answer create(ServerPlayer player, String name) {
        if (of(player) != null) return no("already_member");
        if (!name.matches("[A-Za-z0-9_]{3,16}")) return no("bad_name");
        if (byName(name) != null) return no("name_taken", name);
        Faction faction = new Faction(UUID.randomUUID(), name);
        enter(faction);
        add(faction, player, Rank.LEADER);
        return yes("created", name);
    }

    private void enter(Faction faction) {
        factions.put(faction.id, faction);
        faction.chest.addListener(chest -> setDirty());
    }

    public Answer disband(ServerPlayer player) {
        Faction faction = of(player);
        if (faction == null) return no("no_faction");
        if (faction.members.get(player.getUUID()) != Rank.LEADER) return no("leader_only");
        if (!faction.chest.isEmpty()) return no("chest_full");
        tell(faction, message("disbanded", faction.name));
        refund(player, faction);
        remove(faction);
        return yes("done");
    }

    private void remove(Faction faction) {
        factions.remove(faction.id);
        faction.claims.forEach(land::remove);
        faction.members.keySet().forEach(memberships::remove);
        factions.values().forEach(other -> other.friends.remove(faction.id));
        PlayerTeam team = server.getScoreboard().getPlayerTeam(faction.team());
        if (team != null) server.getScoreboard().removePlayerTeam(team);
        setDirty();
    }

    public Answer invite(ServerPlayer player, ServerPlayer guest) {
        Faction faction = of(player);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        if (of(guest) != null) return no("target_has_faction", guest.getDisplayName());
        if (faction.asking.contains(guest.getUUID())) {
            faction.invited.add(guest.getUUID());
            return join(guest, faction.name);
        }
        faction.invited.add(guest.getUUID());
        return yes("invited", guest.getDisplayName());
    }

    public Answer join(ServerPlayer player, String name) {
        if (of(player) != null) return no("already_member");
        Faction faction = byName(name);
        if (faction == null) return no("unknown", name);
        if (!faction.invited.contains(player.getUUID())) return no("not_invited", faction.name);
        if (faction.members.size() >= faction.most()) return no("full", faction.most());
        faction.invited.remove(player.getUUID());
        factions.values().forEach(each -> each.asking.remove(player.getUUID()));
        add(faction, player, Rank.MEMBER);
        tell(faction, message("joined", player.getDisplayName()));
        return yes("welcome", faction.name);
    }

    /** For those who were not invited: the officers see them in the list of the members. */
    public Answer apply(ServerPlayer player, String name) {
        Faction faction = byName(name);
        if (of(player) != null || faction == null || faction.invited.contains(player.getUUID())) return join(player, name);
        if (faction.members.size() >= faction.most()) return no("full", faction.most());
        if (!faction.asking.add(player.getUUID())) return no("asked_already", faction.name);
        meet(player);
        for (Map.Entry<UUID, Rank> member : faction.members.entrySet()) {
            ServerPlayer officer = member.getValue() == Rank.MEMBER ? null : server.getPlayerList().getPlayer(member.getKey());
            if (officer != null) officer.sendSystemMessage(message("asks", player.getDisplayName()).copy().withStyle(style -> style.withUnderlined(true)
                    .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/f invite " + player.getGameProfile().getName()))));
        }
        return yes("asked", faction.name);
    }

    private void add(Faction faction, ServerPlayer player, Rank rank) {
        faction.members.put(player.getUUID(), rank);
        memberships.put(player.getUUID(), faction);
        meet(player);
        Milestones.reach(player, "faction");
    }

    public Answer leave(ServerPlayer player) {
        Faction faction = of(player);
        if (faction == null) return no("no_faction");
        if (faction.members.get(player.getUUID()) == Rank.LEADER) {
            if (faction.members.size() > 1) return no("leader_stays");
            if (!faction.chest.isEmpty()) return no("chest_full");
            refund(player, faction);
            remove(faction);
            return yes("left", faction.name);
        }
        drop(faction, player.getUUID());
        tell(faction, message("gone", player.getDisplayName()));
        return yes("left", faction.name);
    }

    private void drop(Faction faction, UUID player) {
        faction.members.remove(player);
        memberships.remove(player);
        ServerScoreboard scoreboard = server.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(faction.team());
        if (team != null && scoreboard.getPlayersTeam(nameOf(player)) == team) scoreboard.removePlayerFromTeam(nameOf(player), team);
        setDirty();
    }

    public Answer kick(ServerPlayer player, String name) {
        Faction faction = of(player);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        UUID target = member(faction, name);
        if (target == null) return no("not_member", name);
        if (faction.members.get(target).compareTo(faction.members.get(player.getUUID())) >= 0) return no("rank_too_high", name);
        tell(faction, message("kicked", nameOf(target)));
        drop(faction, target);
        return yes("done");
    }

    /** The leader hands out ranks. Giving the last one away makes the leader an officer. */
    public Answer rank(ServerPlayer player, String name, Rank rank) {
        Faction faction = of(player);
        if (faction == null) return no("no_faction");
        if (faction.members.get(player.getUUID()) != Rank.LEADER) return no("leader_only");
        UUID target = member(faction, name);
        if (target == null || target.equals(player.getUUID())) return no("not_member", name);
        if (rank == Rank.LEADER) faction.members.put(player.getUUID(), Rank.OFFICER);
        faction.members.put(target, rank);
        setDirty();
        tell(faction, message("ranked", nameOf(target), Component.translatable("faction.repalamod.rank." + rank.name().toLowerCase(java.util.Locale.ROOT))));
        return yes("done");
    }

    @Nullable
    private UUID member(Faction faction, String name) {
        return faction.members.keySet().stream().filter(id -> nameOf(id).equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    // --- Level, chest and bank --------------------------------------------------------------------------------------

    /** What a member does well counts for the faction: more power, and a bigger chest. */
    public static void earn(ServerPlayer player, int points) {
        if (!FactionEvents.on()) return;
        Factions factions = of(player.server);
        Faction faction = factions.of(player);
        if (faction == null) return;
        int before = faction.level();
        faction.earn(points);
        factions.setDirty();
        if (faction.level() == before) return;
        factions.tell(faction, message("level_up", faction.level(), FactionChest.rows(faction.level())));
        for (UUID id : faction.members.keySet()) {
            ServerPlayer member = player.server.getPlayerList().getPlayer(id);
            if (member == null) continue;
            member.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.8F);
            if (faction.level() >= 5) Milestones.reach(member, "faction_level");
        }
    }

    public Answer openChest(ServerPlayer player) {
        return FactionChest.open(this, player);
    }

    /** Positive to put money in, which anyone may do; negative to take some out, for the officers. */
    public Answer bank(ServerPlayer player, long amount) {
        Faction faction = of(player);
        if (!Economy.on()) return no("no_bank");
        Answer refused = amount < 0 ? officer(player, faction) : faction == null ? no("no_faction") : null;
        if (refused != null) return refused;
        if (amount == 0 || faction.bank + amount < 0 || faction.bank + amount > MOST_IN_BANK) return no("bank_amount", Economy.text(faction.bank));
        if (!Economy.of(server).change(player, -amount)) return no("bank_poor");
        faction.bank += amount;
        faction.moved(player.getGameProfile().getName(), amount);
        setDirty();
        Answer answer = yes(amount > 0 ? "deposited" : "withdrawn", player.getDisplayName(), Economy.text(Math.abs(amount)), Economy.text(faction.bank));
        for (UUID id : faction.members.keySet()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member != null && member != player) member.sendSystemMessage(answer.message());
        }
        return answer;
    }

    /** One level more for a building of the village. */
    public Answer build(ServerPlayer player, Village building) {
        Faction faction = of(player);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        int level = faction.village(building);
        if (level >= Village.TOP) return no("village_top");
        if (faction.level() < Village.needed(level)) return no("village_level", Village.needed(level));
        long cost = Economy.on() ? Village.cost(level) : 0;
        if (faction.bank < cost) return no("bank_amount", Economy.text(faction.bank));
        faction.bank -= cost;
        if (cost > 0) faction.moved(player.getGameProfile().getName(), -cost);
        faction.build(building);
        setDirty();
        Component name = Component.translatable("village.repalamod." + building.id());
        tell(faction, message("village_built", name, level + 1));
        return yes("village_built", name, level + 1);
    }

    private void refund(ServerPlayer leader, Faction faction) {
        if (faction.bank > 0) Economy.of(server).change(leader, faction.bank);
        faction.bank = 0;
    }

    // --- Land -------------------------------------------------------------------------------------------------------

    /** Free land next to one's own, or the border of a faction that owns more than its power can hold. */
    public Answer claim(ServerPlayer player, Claim claim) {
        Faction faction = of(player);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        Faction owner = at(claim);
        if (owner == faction) return no("already_ours");
        if (claim.dimension() == MiningWorld.KEY) return no("mining");
        if (faction.claims.size() + 1 > power(faction)) return no("too_little_power", faction.claims.size(), (int) power(faction));
        boolean first = faction.claims.stream().noneMatch(own -> own.dimension() == claim.dimension());
        if (!first && !touches(claim, faction)) return no("not_connected");
        if (owner != null) {
            if (allied(faction, owner)) return no("ally_land", owner.name);
            if (owner.claims.size() <= power(owner)) return no("protected", owner.name);
            if (surrounded(claim, owner)) return no("not_border", owner.name);
            release(owner, claim);
            tell(owner, message("lost_land", faction.name, claim.x() * 16 + 8, claim.z() * 16 + 8));
        }
        faction.claims.add(claim);
        land.put(claim, faction);
        setDirty();
        return yes("claimed", faction.claims.size(), (int) power(faction));
    }

    private boolean touches(Claim claim, Faction faction) {
        for (Claim next : claim.around()) if (at(next) == faction) return true;
        return false;
    }

    private boolean surrounded(Claim claim, Faction owner) {
        for (Claim next : claim.around()) if (at(next) != owner) return false;
        return true;
    }

    private void release(Faction faction, Claim claim) {
        faction.claims.remove(claim);
        land.remove(claim);
        if (faction.home != null && faction.home.dimension() == claim.dimension() && faction.home.pos().getX() >> 4 == claim.x() && faction.home.pos().getZ() >> 4 == claim.z()) faction.home = null;
        setDirty();
    }

    public Answer unclaim(ServerPlayer player, Claim claim) {
        Faction faction = of(player);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        if (at(claim) != faction) return no("not_ours");
        release(faction, claim);
        return yes("unclaimed", faction.claims.size(), (int) power(faction));
    }

    public Answer setHome(ServerPlayer player) {
        Faction faction = of(player);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        if (at(Claim.of(player.level(), player.blockPosition())) != faction) return no("not_ours");
        faction.home = GlobalPos.of(player.level().dimension(), player.blockPosition());
        setDirty();
        return yes("home_set");
    }

    // --- Diplomacy --------------------------------------------------------------------------------------------------

    public Answer ally(ServerPlayer player, String name) {
        Faction faction = of(player), other = byName(name);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        if (other == null || other == faction) return no("unknown", name);
        if (allied(faction, other)) return no("already_allied", other.name);
        faction.friends.add(other.id);
        setDirty();
        if (!allied(faction, other)) {
            tell(other, message("ally_request", faction.name));
            return yes("ally_asked", other.name);
        }
        tell(other, message("ally_made", faction.name));
        tell(faction, message("ally_made", other.name));
        return yes("done");
    }

    public Answer neutral(ServerPlayer player, String name) {
        Faction faction = of(player), other = byName(name);
        Answer refused = officer(player, faction);
        if (refused != null) return refused;
        if (other == null || other == faction) return no("unknown", name);
        if (!faction.friends.remove(other.id) & !other.friends.remove(faction.id)) return no("not_allied", other.name);
        setDirty();
        tell(other, message("ally_ended", faction.name));
        return yes("ally_ended", other.name);
    }

    // --- Messages ---------------------------------------------------------------------------------------------------

    public void tell(Faction faction, Component message) {
        for (UUID member : faction.members.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player != null) player.sendSystemMessage(message);
        }
    }

    @Nullable
    private static Answer officer(ServerPlayer player, @Nullable Faction faction) {
        if (faction == null) return no("no_faction");
        return faction.members.get(player.getUUID()) == Rank.MEMBER ? no("officer_only") : null;
    }

    static Component message(String key, Object... values) {
        return Component.translatable("faction.repalamod." + key, values).withStyle(ChatFormatting.YELLOW);
    }

    static Answer yes(String key, Object... values) {
        return new Answer(true, Component.translatable("faction.repalamod." + key, values).withStyle(ChatFormatting.GREEN));
    }

    static Answer no(String key, Object... values) {
        return new Answer(false, Component.translatable("faction.repalamod." + key, values).withStyle(ChatFormatting.RED));
    }

    // --- Teams and saving -------------------------------------------------------------------------------------------

    /** A team the player already has from something else is left alone. */
    private void joinTeam(Faction faction, String player) {
        ServerScoreboard scoreboard = server.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(faction.team()), current = scoreboard.getPlayersTeam(player);
        if (team == null) {
            team = scoreboard.addPlayerTeam(faction.team());
            team.setDisplayName(Component.literal(faction.name));
            team.setPlayerPrefix(Component.literal("[" + faction.name + "] ").withStyle(ChatFormatting.GOLD));
            team.setAllowFriendlyFire(false);
        }
        if (current == null || current.getName().startsWith("rp_") && current != team) scoreboard.addPlayerToTeam(player, team);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag factionList = new ListTag(), playerList = new ListTag();
        factions.values().forEach(faction -> factionList.add(faction.save()));
        players.forEach((id, known) -> {
            CompoundTag player = new CompoundTag();
            player.putUUID("Id", id);
            player.putString("Name", known.name);
            if (!Double.isNaN(known.power)) player.putDouble("Power", known.power);
            playerList.add(player);
        });
        tag.put("Factions", factionList);
        tag.put("Players", playerList);
        return tag;
    }

    /** Public for the tests. */
    public static Factions load(MinecraftServer server, CompoundTag tag) {
        Factions data = new Factions(server);
        for (Tag entry : tag.getList("Factions", Tag.TAG_COMPOUND)) {
            Faction faction = Faction.load((CompoundTag) entry);
            data.enter(faction);
            faction.claims.forEach(claim -> data.land.put(claim, faction));
            faction.members.keySet().forEach(member -> data.memberships.put(member, faction));
        }
        for (Tag entry : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag player = (CompoundTag) entry;
            Known known = data.known(player.getUUID("Id"));
            known.name = player.getString("Name");
            if (player.contains("Power")) known.power = player.getDouble("Power");
        }
        return data;
    }
}
