package net.mew.repalamod.content.quest;

import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TimeZone;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Three missions a day for each player, drawn from their name and the date, each from another job. They count by
 * themselves and are paid in the menu; the three together give a box, and each seventh day in a row a legendary stone.
 */
public final class Quests extends SavedData {
    public static final int COUNT = 3, WEEK = 7;
    static final long DAY = 24L * 60 * 60 * 1000;
    private static final double[] SIZE = {0.5, 1, 1.5};
    public static final int[] MONEY = {150, 300, 600}, JOB_XP = {200, 400, 800};
    private static final String FILE = "repalamod_quests";

    /** One line of the page. */
    public record Quest(Contract kind, int goal, int done, boolean paid) {
        public boolean finished() {
            return done >= goal;
        }
    }

    /** {@code streak}: full days in a row. {@code left}: seconds before the next three. */
    public record View(List<Quest> quests, boolean boxTaken, int streak, int left, Component message) {
        public View(FriendlyByteBuf buffer) {
            this(buffer.readList(b -> new Quest(b.readEnum(Contract.class), b.readVarInt(), b.readVarInt(), b.readBoolean())), buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt(), buffer.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeCollection(quests, (b, quest) -> {
                b.writeEnum(quest.kind).writeVarInt(quest.goal).writeVarInt(quest.done);
                b.writeBoolean(quest.paid);
            });
            buffer.writeBoolean(boxTaken);
            buffer.writeVarInt(streak).writeVarInt(left).writeComponent(message);
        }
    }

    private static final class Book {
        private long day = -1, lastFull = -10;
        private int streak;
        private final List<Contract> kinds = new ArrayList<>();
        private int[] done = new int[COUNT];
        private boolean[] paid = new boolean[COUNT];
        private boolean box;
    }

    private final Map<UUID, Book> books = new HashMap<>();

    public static Quests of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Quests::load, Quests::new, FILE);
    }

    /** The clock of the server, so that days begin at its midnight. */
    public static long now() {
        long now = System.currentTimeMillis();
        return now + TimeZone.getDefault().getOffset(now);
    }

    private static int goal(Contract kind, int place) {
        return Math.max(1, (int) Math.round(kind.goal * SIZE[place]));
    }

    private Book book(UUID player, long now) {
        Book book = books.computeIfAbsent(player, id -> new Book());
        long day = now / DAY;
        if (book.day == day && book.kinds.size() == COUNT) return book;
        book.day = day;
        book.done = new int[COUNT];
        book.paid = new boolean[COUNT];
        book.box = false;
        book.kinds.clear();
        List<Contract> all = new ArrayList<>(Stream.of(Contract.values()).filter(Contract::possible).toList());
        Collections.shuffle(all, new Random(player.getLeastSignificantBits() * 31 + day * 0x9E3779B97F4A7C15L));
        for (Contract kind : all) {
            if (book.kinds.size() < COUNT && book.kinds.stream().noneMatch(other -> other.job == kind.job)) book.kinds.add(kind);
        }
        if (book.lastFull < day - 1) book.streak = 0;
        setDirty();
        return book;
    }

    /** See {@code Contracts.count}: the same actions move the quests of the day. */
    public static void count(ServerPlayer player, Object what) {
        if (Profiles.server().is(Toggle.QUESTS)) of(player.server).count(player, what, now());
    }

    void count(ServerPlayer player, Object what, long now) {
        Book book = book(player.getUUID(), now);
        for (int i = 0; i < COUNT; i++) {
            Contract kind = book.kinds.get(i);
            int goal = goal(kind, i);
            if (book.done[i] >= goal || !kind.counts(what)) continue;
            setDirty();
            if (++book.done[i] < goal) continue;
            player.displayClientMessage(Component.translatable("message.repalamod.quest.done").withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.6F);
        }
    }

    public View answer(ServerPlayer player, Ask ask) {
        return answer(player, ask, now());
    }

    /** The first number is the quest to be paid for, or the count of quests for the box. */
    View answer(ServerPlayer player, Ask ask, long now) {
        Book book = book(player.getUUID(), now);
        Component message = CommonComponents.EMPTY;
        if (ask.action() == net.mew.repalamod.content.hub.Hub.Action.TAKE && ask.first() >= 0 && ask.first() <= COUNT) {
            message = ask.first() == COUNT ? box(player, book) : pay(player, book, (int) ask.first());
        }
        List<Quest> quests = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) quests.add(new Quest(book.kinds.get(i), goal(book.kinds.get(i), i), book.done[i], book.paid[i]));
        return new View(quests, book.box, book.streak, (int) ((DAY - now % DAY) / 1000), message);
    }

    private Component pay(ServerPlayer player, Book book, int i) {
        if (book.paid[i] || book.done[i] < goal(book.kinds.get(i), i)) return CommonComponents.EMPTY;
        book.paid[i] = true;
        setDirty();
        Economy.reward(player, MONEY[i]);
        SeasonPass.earn(player, 10 + 5 * i);
        Jobs.give(player, book.kinds.get(i).job, JOB_XP[i]);
        player.giveExperiencePoints(20 * (i + 1));
        return Component.translatable("quest.repalamod.paid").withStyle(ChatFormatting.GREEN);
    }

    private Component box(ServerPlayer player, Book book) {
        for (boolean paid : book.paid) if (!paid) return Component.translatable("quest.repalamod.unfinished").withStyle(ChatFormatting.RED);
        if (book.box) return CommonComponents.EMPTY;
        book.box = true;
        book.streak++;
        book.lastFull = book.day;
        setDirty();
        Gadgets.open(player, "gameplay/contract");
        Ranking.of(player.server).quests(player);
        Milestones.reach(player, "quests");
        if (book.streak % WEEK == 0) {
            ItemStack stone = new ItemStack(ModItems.LEGENDARY_STONE_RANDOM.get());
            if (!player.getInventory().add(stone)) player.drop(stone, false);
            Milestones.reach(player, "quests_week");
        }
        return Component.translatable("quest.repalamod.box_taken", book.streak).withStyle(ChatFormatting.GOLD);
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        books.forEach((id, book) -> {
            // of those who stopped playing only a streak would matter, and it is lost
            if (book.day < now() / DAY - 2) return;
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putLong("Day", book.day);
            saved.putLong("LastFull", book.lastFull);
            saved.putInt("Streak", book.streak);
            saved.putString("Kinds", String.join(",", book.kinds.stream().map(Contract::id).toList()));
            saved.putIntArray("Done", book.done);
            int paid = 0;
            for (int i = 0; i < COUNT; i++) if (book.paid[i]) paid |= 1 << i;
            saved.putInt("Paid", paid);
            saved.putBoolean("Box", book.box);
            list.add(saved);
        });
        tag.put("Books", list);
        return tag;
    }

    static Quests load(CompoundTag tag) {
        Quests quests = new Quests();
        for (Tag entry : tag.getList("Books", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Book book = new Book();
            book.lastFull = saved.getLong("LastFull");
            book.streak = saved.getInt("Streak");
            int[] done = saved.getIntArray("Done");
            String[] kinds = saved.getString("Kinds").split(",");
            // anything unreadable is drawn again
            if (done.length == COUNT && kinds.length == COUNT) {
                book.day = saved.getLong("Day");
                book.done = done;
                for (String kind : kinds) book.kinds.add(Contract.byId(kind));
                for (int i = 0; i < COUNT; i++) book.paid[i] = (saved.getInt("Paid") & 1 << i) != 0;
                book.box = saved.getBoolean("Box");
            }
            quests.books.put(saved.getUUID("Player"), book);
        }
        return quests;
    }
}
