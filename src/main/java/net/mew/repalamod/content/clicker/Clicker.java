package net.mew.repalamod.content.clicker;

import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.quest.Quests;
import net.mew.repalamod.registry.ModBlocks;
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
import net.minecraft.util.Mth;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The little game of the menu: clicks give nuggets, nuggets buy machines that make more of them, and a few are changed
 * into money each day. The server counts everything; the client only draws what happens between two answers.
 */
public final class Clicker extends SavedData {
    public enum Machine {
        PICKAXE(ModItems.AMETHYST_PICKAXE, 15, 0.2), PLANTER(ModItems.AMETHYST_SEEDPLANTER, 120, 1.5), COBBLEBREAKER(ModBlocks.COBBLEBREAKER, 1_300, 9),
        CRUSHER(ModBlocks.CRUSHER, 14_000, 50), FURNACE(ModBlocks.PALADIUM_FURNACE, 160_000, 280), PALAMACHINE(ModBlocks.PALAMACHINE, 1_900_000, 1_500),
        LUCKY_BLOCK(ModBlocks.PALADIUM_LUCKY_BLOCK, 22_000_000, 8_200), PORTAL(ModBlocks.ENDIUM_PORTAL_HEART, 300_000_000, 46_000);

        public final Supplier<? extends ItemLike> icon;
        private final double cost;
        public final double making;

        Machine(Supplier<? extends ItemLike> icon, double cost, double making) {
            this.icon = icon;
            this.cost = cost;
            this.making = making;
        }

        /** Each one is dearer than the last by 15 %. */
        public double cost(int owned) {
            return Math.ceil(cost * Math.pow(1.15, owned));
        }
    }

    /** What the page shows. {@code cash} is the money it may still give today. */
    public record View(double nuggets, int[] owned, int glove, long cash, Component message) {
        public View(FriendlyByteBuf buffer) {
            this(buffer.readDouble(), buffer.readVarIntArray(Machine.values().length), buffer.readVarInt(), buffer.readVarLong(), buffer.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeDouble(nuggets);
            buffer.writeVarIntArray(owned).writeVarInt(glove).writeVarLong(cash).writeComponent(message);
        }

        public double perSecond() {
            return Clicker.perSecond(owned);
        }

        public double perClick() {
            return Clicker.perClick(owned, glove);
        }
    }

    /** Nuggets for one $, and the $ given in a day at most. */
    public static final int RATE = 1_000;
    public static final long DAILY = 1_000;
    private static final int CLICKS_PER_SECOND = 15, MOST_AWAY = 2 * 60 * 60, MAX_OWNED = 500, MAX_GLOVE = 20;
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final String FILE = "repalamod_clicker";

    private static final class Game {
        private double nuggets, budget = CLICKS_PER_SECOND;
        private int[] owned = new int[Machine.values().length];
        private int glove;
        private long seen = Quests.now(), day, cashed;
    }

    private final Map<UUID, Game> games = new HashMap<>();

    public static Clicker of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Clicker::load, Clicker::new, FILE);
    }

    static double perSecond(int[] owned) {
        double sum = 0;
        for (Machine machine : Machine.values()) sum += machine.making * owned[machine.ordinal()];
        return sum;
    }

    /** Doubled by each glove, plus a little of what the machines make, so that clicking stays worth it. */
    static double perClick(int[] owned, int glove) {
        return Math.pow(2, glove) + perSecond(owned) * 0.02;
    }

    public static double gloveCost(int glove) {
        return 100 * Math.pow(6, glove);
    }

    // --- The page ----------------------------------------------------------------------------------------------------

    public View answer(ServerPlayer player, Ask ask) {
        return answer(player, ask, Quests.now());
    }

    /** The first number is a count of clicks, or the machine to buy; one more machine than there are is the glove. */
    View answer(ServerPlayer player, Ask ask, long now) {
        Game game = games.computeIfAbsent(player.getUUID(), id -> new Game());
        double seconds = Mth.clamp((now - game.seen) / 1000.0, 0, MOST_AWAY);
        game.seen = now;
        game.nuggets += perSecond(game.owned) * seconds;
        game.budget = Math.min(2 * CLICKS_PER_SECOND, game.budget + seconds * CLICKS_PER_SECOND);
        Component message = CommonComponents.EMPTY;
        switch (ask.action()) {
            case CLICK -> {
                double clicks = Mth.clamp(ask.first(), 0, (long) game.budget);
                game.budget -= clicks;
                game.nuggets += clicks * perClick(game.owned, game.glove);
            }
            case BUY -> message = buy(player, game, ask.first());
            case SELL -> message = cash(player, game, now);
            default -> {}
        }
        setDirty();
        return new View(game.nuggets, game.owned.clone(), game.glove, left(game, now), message);
    }

    private static Component buy(ServerPlayer player, Game game, long what) {
        boolean glove = what == Machine.values().length;
        if (what < 0 || what > Machine.values().length) return CommonComponents.EMPTY;
        double cost = glove ? gloveCost(game.glove) : Machine.values()[(int) what].cost(game.owned[(int) what]);
        if (glove ? game.glove >= MAX_GLOVE : game.owned[(int) what] >= MAX_OWNED) return no("most");
        if (game.nuggets < cost) return no("too_few");
        game.nuggets -= cost;
        if (glove) game.glove++;
        else game.owned[(int) what]++;
        if (what == Machine.PORTAL.ordinal()) Milestones.reach(player, "clicker");
        return CommonComponents.EMPTY;
    }

    private static long left(Game game, long now) {
        if (!Economy.on()) return 0;
        return now / DAY == game.day ? Math.max(0, DAILY - game.cashed) : DAILY;
    }

    private static Component cash(ServerPlayer player, Game game, long now) {
        long left = left(game, now), money = Math.min(left, (long) (game.nuggets / RATE));
        if (left <= 0) return no("tomorrow");
        if (money <= 0) return no("too_few");
        if (now / DAY != game.day) {
            game.day = now / DAY;
            game.cashed = 0;
        }
        game.cashed += money;
        game.nuggets -= (double) money * RATE;
        Economy.of(player.server).change(player, money);
        return Component.translatable("clicker.repalamod.cashed", Economy.text(money)).withStyle(ChatFormatting.GREEN);
    }

    private static Component no(String key) {
        return Component.translatable("clicker.repalamod." + key).withStyle(ChatFormatting.RED);
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        games.forEach((id, game) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putDouble("Nuggets", game.nuggets);
            saved.putIntArray("Owned", game.owned);
            saved.putInt("Glove", game.glove);
            saved.putLong("Seen", game.seen);
            saved.putLong("Day", game.day);
            saved.putLong("Cashed", game.cashed);
            list.add(saved);
        });
        tag.put("Games", list);
        return tag;
    }

    public static Clicker load(CompoundTag tag) {
        Clicker clicker = new Clicker();
        for (Tag entry : tag.getList("Games", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Game game = new Game();
            double nuggets = saved.getDouble("Nuggets");
            game.nuggets = Double.isFinite(nuggets) ? Math.max(0, nuggets) : 0;
            int[] owned = saved.getIntArray("Owned");
            for (int i = 0; i < Math.min(owned.length, game.owned.length); i++) game.owned[i] = Mth.clamp(owned[i], 0, MAX_OWNED);
            game.glove = Mth.clamp(saved.getInt("Glove"), 0, MAX_GLOVE);
            game.seen = saved.getLong("Seen");
            game.day = saved.getLong("Day");
            game.cashed = saved.getLong("Cashed");
            clicker.games.put(saved.getUUID("Player"), game);
        }
        return clicker;
    }
}
