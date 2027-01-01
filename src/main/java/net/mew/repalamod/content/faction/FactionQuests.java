package net.mew.repalamod.content.faction;

import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.quest.Quests;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/** Three missions a week for the whole faction: what each member does counts. They pay the bank and the experience of the faction by themselves. */
public final class FactionQuests {
    public static final int COUNT = 3;
    public static final int[] MONEY = {1000, 2000, 4000}, EXPERIENCE = {40, 80, 160};
    private static final int[] SIZE = {4, 8, 12};
    private static final long WEEK = 7L * 24 * 60 * 60 * 1000, MONDAY = 4L * 24 * 60 * 60 * 1000;

    private long week = -1;
    private final List<Contract> kinds = new ArrayList<>();
    public int[] done = new int[COUNT];

    public static int goal(Contract kind, int place) {
        return kind.goal * SIZE[place];
    }

    /** Seconds before the next ones, on Monday at midnight. */
    static int left(long now) {
        return (int) ((WEEK - Math.floorMod(now - MONDAY, WEEK)) / 1000);
    }

    public List<Contract> of(Faction faction, long now) {
        long current = Math.floorDiv(now - MONDAY, WEEK);
        if (current == week && kinds.size() == COUNT) return kinds;
        week = current;
        done = new int[COUNT];
        kinds.clear();
        List<Contract> all = new ArrayList<>(Stream.of(Contract.values()).filter(Contract::possible).toList());
        Collections.shuffle(all, new Random(faction.id.getLeastSignificantBits() * 31 + current * 0x9E3779B97F4A7C15L));
        for (Contract kind : all) if (kinds.size() < COUNT && kinds.stream().noneMatch(other -> other.job == kind.job)) kinds.add(kind);
        return kinds;
    }

    /** See {@code Contracts.count}. */
    public static void count(ServerPlayer player, Object what) {
        if (FactionEvents.on() && Profiles.server().is(Toggle.QUESTS)) count(player, what, Quests.now());
    }

    public static void count(ServerPlayer player, Object what, long now) {
        Factions factions = Factions.of(player.server);
        Faction faction = factions.of(player);
        if (faction == null) return;
        FactionQuests quests = faction.quests;
        List<Contract> kinds = quests.of(faction, now);
        for (int i = 0; i < COUNT; i++) {
            int goal = goal(kinds.get(i), i);
            if (quests.done[i] >= goal || !kinds.get(i).counts(what)) continue;
            factions.setDirty();
            if (++quests.done[i] < goal) continue;
            long money = Economy.on() ? money(i, faction.village(Village.MARKET)) : 0;
            faction.bank += money;
            factions.tell(faction, Factions.message("quest_done", i + 1, Economy.text(money), EXPERIENCE[i]));
            Factions.earn(player, EXPERIENCE[i]);
        }
    }

    public static long money(int place, int market) {
        return MONEY[place] * (100L + market * Village.MARKET.gain) / 100;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Week", week);
        tag.putIntArray("Kinds", kinds.stream().map(Enum::ordinal).toList());
        tag.putIntArray("Done", done);
        return tag;
    }

    void load(CompoundTag tag) {
        int[] saved = tag.getIntArray("Kinds"), counts = tag.getIntArray("Done");
        if (saved.length != COUNT || counts.length != COUNT) return;
        week = tag.getLong("Week");
        for (int kind : saved) kinds.add(Contract.values()[Math.floorMod(kind, Contract.values().length)]);
        done = counts;
    }
}
