package net.mew.repalamod.content.clicker;

import java.util.Arrays;
import java.util.BitSet;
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
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
        LUCKY_BLOCK(ModBlocks.PALADIUM_LUCKY_BLOCK, 22_000_000, 8_200), PORTAL(ModBlocks.ENDIUM_PORTAL_HEART, 300_000_000, 46_000),
        TOTEM(ModBlocks.FERTILITY_TOTEM, 4.2e9, 260_000), BARN(ModBlocks.BARN_MANAGER, 6e10, 1.5e6), GEODE_CRUSHER(ModBlocks.GEODE_CRUSHER, 9e11, 9e6), ENDIUM(ModBlocks.ENDIUM_LUCKY_BLOCK, 1.4e13, 6e7);

        /** The tools, the machines and the wonders: see {@link Upgrade}. */
        public int category() {
            return this == PICKAXE || this == PLANTER || this == COBBLEBREAKER ? 0 : this == LUCKY_BLOCK || ordinal() >= PORTAL.ordinal() && this != GEODE_CRUSHER ? 2 : 1;
        }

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

    /** What the page shows. {@code cash} is the money it may still give today, {@code all} every nugget ever made, {@code skin} the thing clicked on. */
    public record View(double nuggets, double all, int[] owned, BitSet upgrades, int skin, int color, long cash, List<ClickerShop.Offer> offers, int day, int week, Component message) {
        public View(FriendlyByteBuf buffer) {
            this(buffer.readDouble(), buffer.readDouble(), buffer.readVarIntArray(Machine.values().length), buffer.readBitSet(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarLong(),
                    buffer.readList(b -> new ClickerShop.Offer(b.readItem(), b.readDouble(), b.readVarInt())), buffer.readVarInt(), buffer.readVarInt(), buffer.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeDouble(nuggets).writeDouble(all);
            buffer.writeVarIntArray(owned).writeBitSet(upgrades);
            buffer.writeVarInt(skin).writeVarInt(color).writeVarLong(cash);
            buffer.writeCollection(offers, (b, offer) -> {
                b.writeItem(offer.stack()).writeDouble(offer.price());
                b.writeVarInt(offer.left());
            });
            buffer.writeVarInt(day).writeVarInt(week).writeComponent(message);
        }

        public double perSecond() {
            return Clicker.perSecond(owned, upgrades);
        }

        public double perSecond(Machine machine) {
            return Clicker.perSecond(machine, owned, upgrades);
        }

        public double perClick() {
            return Clicker.perClick(owned, upgrades);
        }
    }

    /** What may be clicked on: the ore, then each building that one owns. */
    public static ItemLike skin(int skin) {
        return skin <= 0 || skin > Machine.values().length ? ModBlocks.PALADIUM_ORE.get() : Machine.values()[skin - 1].icon.get();
    }

    public static final int COLORS = 6;
    /** Nuggets for one $, and the $ given in a day at most. */
    public static final int RATE = 1_000;
    public static final long DAILY = 1_000;
    private static final int CLICKS_PER_SECOND = 15, MOST_AWAY = 2 * 60 * 60, MAX_OWNED = 500;
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final String FILE = "repalamod_clicker";

    private static final class Game {
        private double nuggets, all, budget = CLICKS_PER_SECOND;
        private final int[] owned = new int[Machine.values().length], bought = new int[ClickerShop.ALL];
        private final BitSet upgrades = new BitSet();
        private int skin, color;
        private long seen = Quests.now(), day, cashed, shelf;

        private void earn(double more) {
            nuggets += more;
            all += more;
        }
    }

    private final Map<UUID, Game> games = new HashMap<>();

    public static Clicker of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Clicker::load, Clicker::new, FILE);
    }

    static double perSecond(Machine machine, int[] owned, BitSet upgrades) {
        double part = 1;
        for (int i = upgrades.nextSetBit(0); i >= 0 && i < Upgrade.ALL.size(); i = upgrades.nextSetBit(i + 1)) part += Upgrade.ALL.get(i).helps(machine, owned);
        return machine.making * owned[machine.ordinal()] * part;
    }

    static double perSecond(int[] owned, BitSet upgrades) {
        double sum = 0;
        for (Machine machine : Machine.values()) sum += perSecond(machine, owned, upgrades);
        return sum;
    }

    /** Doubled by each upgrade of the click, plus a little of what the buildings make, so that clicking stays worth it. */
    static double perClick(int[] owned, BitSet upgrades) {
        double click = 1;
        for (int i = 0; i < Upgrade.ALL.size(); i++) if (upgrades.get(i) && Upgrade.ALL.get(i).type() == Upgrade.Type.CLICK) click *= Upgrade.ALL.get(i).modifier();
        return click + perSecond(owned, upgrades) * 0.02;
    }

    // --- The page ----------------------------------------------------------------------------------------------------

    public View answer(ServerPlayer player, Ask ask) {
        return answer(player, ask, Quests.now());
    }

    /** The first number is a count of clicks, or the thing to buy: the second says whether it is a building, an upgrade or an offer of the shop. */
    View answer(ServerPlayer player, Ask ask, long now) {
        Game game = games.computeIfAbsent(player.getUUID(), id -> new Game());
        double seconds = Mth.clamp((now - game.seen) / 1000.0, 0, MOST_AWAY);
        game.seen = now;
        game.earn(perSecond(game.owned, game.upgrades) * seconds);
        game.budget = Math.min(2 * CLICKS_PER_SECOND, game.budget + seconds * CLICKS_PER_SECOND);
        long today = now / DAY;
        if (game.shelf != today) {
            boolean sameWeek = ClickerShop.week(game.shelf) == ClickerShop.week(today);
            Arrays.fill(game.bought, sameWeek ? ClickerShop.WEEKLY : 0, sameWeek ? ClickerShop.JOBS : ClickerShop.ALL, 0);
            game.shelf = today;
        }
        Component message = CommonComponents.EMPTY;
        switch (ask.action()) {
            case CLICK -> {
                double clicks = Mth.clamp(ask.first(), 0, (long) game.budget);
                game.budget -= clicks;
                game.earn(clicks * perClick(game.owned, game.upgrades));
            }
            case BUY -> message = ask.second() == 1 ? upgrade(game, ask.first()) : ask.second() == 2 ? shop(player, game, ask.first(), today) : buy(player, game, ask.first());
            case LIST -> {
                int skin = (int) Mth.clamp(ask.first(), 0, Machine.values().length);
                if (skin == 0 || game.owned[skin - 1] > 0) game.skin = skin;
                game.color = (int) Math.floorMod(ask.second(), (long) COLORS);
            }
            case SELL -> message = cash(player, game, now);
            default -> {}
        }
        setDirty();
        long week = ClickerShop.week(today);
        return new View(game.nuggets, game.all, game.owned.clone(), (BitSet) game.upgrades.clone(), game.skin, game.color, left(game, now), ClickerShop.offers(player.getUUID(), today, perSecond(game.owned, game.upgrades), game.bought),
                (int) ((DAY - now % DAY) / 1000), (int) (((week + 1) * 7 + 4) * DAY / 1000 - now / 1000), message);
    }

    private static Component buy(ServerPlayer player, Game game, long what) {
        if (what < 0 || what >= Machine.values().length) return CommonComponents.EMPTY;
        int machine = (int) what;
        double cost = Machine.values()[machine].cost(game.owned[machine]);
        if (game.owned[machine] >= MAX_OWNED) return no("most");
        if (game.nuggets < cost) return no("too_few");
        game.nuggets -= cost;
        game.owned[machine]++;
        if (what == Machine.PORTAL.ordinal()) Milestones.reach(player, "clicker");
        return CommonComponents.EMPTY;
    }

    private static Component upgrade(Game game, long what) {
        if (what < 0 || what >= Upgrade.ALL.size() || game.upgrades.get((int) what)) return CommonComponents.EMPTY;
        Upgrade upgrade = Upgrade.ALL.get((int) what);
        if (!upgrade.open(game.owned, game.all)) return no("closed");
        if (game.nuggets < upgrade.price()) return no("too_few");
        game.nuggets -= upgrade.price();
        game.upgrades.set((int) what);
        return CommonComponents.EMPTY;
    }

    private static Component shop(ServerPlayer player, Game game, long what, long day) {
        if (what < 0 || what >= ClickerShop.size()) return CommonComponents.EMPTY;
        ClickerShop.Good good = ClickerShop.good(player.getUUID(), (int) what, day);
        int bought = game.bought[(int) what];
        double price = ClickerShop.price(good, perSecond(game.owned, game.upgrades), bought);
        if (bought >= good.most()) return no("sold_out");
        if (game.nuggets < price) return no("too_few");
        game.nuggets -= price;
        game.bought[(int) what]++;
        ItemStack stack = ClickerShop.stack(good);
        Component name = Component.literal(stack.getCount() + " ").append(stack.getHoverName());
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        return Component.translatable("clicker.repalamod.bought", name).withStyle(ChatFormatting.GREEN);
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
            saved.putDouble("All", game.all);
            ListTag upgrades = new ListTag();
            game.upgrades.stream().forEach(i -> upgrades.add(StringTag.valueOf(Upgrade.ALL.get(i).id())));
            saved.put("Upgrades", upgrades);
            saved.putIntArray("Bought", game.bought);
            saved.putLong("Shelf", game.shelf);
            saved.putInt("Skin", game.skin);
            saved.putInt("Color", game.color);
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
            game.all = Math.max(game.nuggets, saved.getDouble("All"));
            Set<String> names = new HashSet<>();
            for (Tag name : saved.getList("Upgrades", Tag.TAG_STRING)) names.add(name.getAsString());
            // the gloves of the versions before 0.21.2
            for (int i = 0; i < saved.getInt("Glove"); i++) names.add("click_" + i);
            for (int i = 0; i < Upgrade.ALL.size(); i++) if (names.contains(Upgrade.ALL.get(i).id())) game.upgrades.set(i);
            int[] bought = saved.getIntArray("Bought");
            System.arraycopy(bought, 0, game.bought, 0, Math.min(bought.length, game.bought.length));
            game.shelf = saved.getLong("Shelf");
            game.skin = Mth.clamp(saved.getInt("Skin"), 0, Machine.values().length);
            game.color = Mth.clamp(saved.getInt("Color"), 0, COLORS - 1);
            game.seen = saved.getLong("Seen");
            game.day = saved.getLong("Day");
            game.cashed = saved.getLong("Cashed");
            clicker.games.put(saved.getUUID("Player"), game);
        }
        return clicker;
    }
}
