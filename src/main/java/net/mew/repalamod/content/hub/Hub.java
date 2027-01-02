package net.mew.repalamod.content.hub;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alignment.Alignments;
import net.mew.repalamod.content.clicker.Clicker;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.economy.ShopStock;
import net.mew.repalamod.content.faction.FactionView;
import net.mew.repalamod.content.job.JobTokens;
import net.mew.repalamod.content.quest.Quests;
import net.mew.repalamod.content.quest.Ranking;
import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.quest.Trixium;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * The menu of the mod: its pages ask the server for what they show, and send back each click. The server answers with
 * the page as it is afterwards and one line of text.
 */
public final class Hub {
    public enum Page {
        JOBS(Toggle.JOBS), QUESTS(Toggle.QUESTS), PASS(Toggle.SEASON_PASS), FACTION(Toggle.FACTIONS), SHOP(Toggle.ECONOMY), MARKET(Toggle.ECONOMY), CLICKER(Toggle.CLICKER), RANKING(null), TRIXIUM(null), ALIGNMENT(Toggle.ALIGNMENT), GUIDE(null);

        @Nullable
        private final Toggle toggle;

        Page(@Nullable Toggle toggle) {
            this.toggle = toggle;
        }

        public boolean in(Profile profile) {
            // nothing to give where the world has no trixium
            if (this == TRIXIUM) return profile.get(Rate.TRIXIUM_ORE) > 0;
            return toggle == null || profile.is(toggle);
        }
    }

    public enum Action { SHOW, BUY, SELL, LIST, TAKE, CREATE, JOIN, INVITE, KICK, PROMOTE, DEMOTE, CLAIM, UNCLAIM, SET_HOME, LEAVE, ALLY, NEUTRAL, CLICK }

    /** From the client. The meaning of the text and of the two numbers depends on the action. */
    public record Ask(Page page, Action action, String text, long first, long second) {
        Ask(FriendlyByteBuf buffer) {
            this(buffer.readEnum(Page.class), buffer.readEnum(Action.class), buffer.readUtf(64), buffer.readLong(), buffer.readLong());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(page).writeEnum(action).writeUtf(text).writeLong(first).writeLong(second);
        }
    }

    public record Shop(long money, List<Shelf> shelves, Component message) {
        Shop(FriendlyByteBuf buffer) {
            this(buffer.readLong(), buffer.readList(Shelf::new), buffer.readComponent());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeLong(money);
            buffer.writeCollection(shelves, (b, shelf) -> shelf.write(b));
            buffer.writeComponent(message);
        }
    }

    public record Shelf(String name, ItemStack icon, List<Good> goods) {
        Shelf(FriendlyByteBuf buffer) {
            this(buffer.readUtf(), buffer.readItem(), buffer.readList(Good::new));
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(name).writeItem(icon).writeCollection(goods, (b, good) -> good.write(b));
        }
    }

    public record Good(ItemStack item, long buy, long sell) {
        Good(FriendlyByteBuf buffer) {
            this(buffer.readItem(), buffer.readVarLong(), buffer.readVarLong());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeItem(item).writeVarLong(buy).writeVarLong(sell);
        }
    }

    /** One page of six listings, among {@code pages}. */
    public record Market(long money, int page, int pages, boolean own, int order, List<Offer> offers, Component message) {
        Market(FriendlyByteBuf buffer) {
            this(buffer.readLong(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(), buffer.readVarInt(), buffer.readList(Offer::new), buffer.readComponent());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeLong(money);
            buffer.writeVarInt(page).writeVarInt(pages).writeBoolean(own);
            buffer.writeVarInt(order).writeCollection(offers, (b, offer) -> offer.write(b));
            buffer.writeComponent(message);
        }
    }

    public record Offer(int id, ItemStack stack, String seller, long price, boolean own, boolean ended) {
        Offer(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readItem(), buffer.readUtf(), buffer.readVarLong(), buffer.readBoolean(), buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(id).writeItem(stack).writeUtf(seller).writeVarLong(price).writeBoolean(own);
            buffer.writeBoolean(ended);
        }
    }

    /** Set by the client: a dedicated server never loads its screens. */
    public static Consumer<Shop> onShop = message -> {};
    public static Consumer<Market> onMarket = message -> {};
    public static Consumer<FactionView> onFaction = message -> {};
    public static Consumer<Clicker.View> onClicker = message -> {};
    public static Consumer<Quests.View> onQuests = message -> {};
    public static Consumer<SeasonPass.View> onPass = message -> {};
    public static Consumer<Ranking.View> onRanking = message -> {};
    public static Consumer<Trixium.View> onTrixium = message -> {};
    public static Consumer<Alignments.View> onAlignment = message -> {};
    /** Shows a page, on the client. */
    public static Consumer<Page> open = page -> {};
    public static final int MARKET_ROWS = 5;

    private Hub() {}

    public static void registerPackets() {
        RepalamodMod.addNetworkMessage(Ask.class, Ask::write, Ask::new, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> {
                if (player != null) answer(player, message);
            });
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Shop.class, Shop::write, Shop::new, (message, context) -> {
            context.get().enqueueWork(() -> onShop.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Market.class, Market::write, Market::new, (message, context) -> {
            context.get().enqueueWork(() -> onMarket.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(FactionView.class, FactionView::write, FactionView::new, (message, context) -> {
            context.get().enqueueWork(() -> onFaction.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Quests.View.class, Quests.View::write, Quests.View::new, (message, context) -> {
            context.get().enqueueWork(() -> onQuests.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Ranking.View.class, Ranking.View::write, Ranking.View::new, (message, context) -> {
            context.get().enqueueWork(() -> onRanking.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Alignments.View.class, Alignments.View::write, Alignments.View::new, (message, context) -> {
            context.get().enqueueWork(() -> onAlignment.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Trixium.View.class, Trixium.View::write, Trixium.View::new, (message, context) -> {
            context.get().enqueueWork(() -> onTrixium.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(SeasonPass.View.class, SeasonPass.View::write, SeasonPass.View::new, (message, context) -> {
            context.get().enqueueWork(() -> onPass.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Clicker.View.class, Clicker.View::write, Clicker.View::new, (message, context) -> {
            context.get().enqueueWork(() -> onClicker.accept(message));
            context.get().setPacketHandled(true);
        });
    }

    private static void send(ServerPlayer player, Object message) {
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    // --- The answers -------------------------------------------------------------------------------------------------

    static void answer(ServerPlayer player, Ask ask) {
        if (!ask.page.in(net.mew.repalamod.profile.Profiles.server()) || !player.isAlive()) return;
        switch (ask.page) {
            case GUIDE -> {}
            case JOBS -> {
                if (ask.action == Action.TAKE) JobTokens.spend(player, (int) ask.first, (int) ask.second);
            }
            case QUESTS -> send(player, Quests.of(player.server).answer(player, ask));
            case PASS -> send(player, SeasonPass.of(player.server).answer(player, ask));
            case RANKING -> send(player, Ranking.of(player.server).view(player, ask.first()));
            case ALIGNMENT -> send(player, Alignments.of(player.server).answer(player, ask));
            case TRIXIUM -> send(player, Trixium.of(player.server).answer(player, ask));
            case CLICKER -> send(player, Clicker.of(player.server).answer(player, ask));
            case FACTION -> send(player, FactionView.answer(player, ask));
            case SHOP -> send(player, shop(player, ask));
            case MARKET -> send(player, market(player, ask));
        }
    }

    static Shop shop(ServerPlayer player, Ask ask) {
        Economy economy = Economy.of(player.server);
        Economy.Answer answer = null;
        if (ask.action == Action.BUY || ask.action == Action.SELL) {
            ShopStock.Entry entry = entry(ask.text);
            int count = (int) Math.max(0, Math.min(64 * 36, ask.first));
            if (entry != null) answer = ask.action == Action.BUY ? economy.buy(player, entry, count) : economy.sell(player, entry, count);
        }
        List<Shelf> shelves = ShopStock.categories().stream().map(category -> new Shelf(category.name(), new ItemStack(category.icon()),
                category.entries().stream().map(entry -> new Good(new ItemStack(entry.item()), entry.buy(), entry.sellNow())).toList())).toList();
        return new Shop(economy.money(player), shelves, text(answer));
    }

    @Nullable
    private static ShopStock.Entry entry(String item) {
        for (ShopStock.Category category : ShopStock.categories()) {
            for (ShopStock.Entry entry : category.entries()) if (String.valueOf(ForgeRegistries.ITEMS.getKey(entry.item())).equals(item)) return entry;
        }
        return null;
    }

    /** The first number is the page, or the price or the listing of the action; the second is the order, plus ten for one's own. */
    static Market market(ServerPlayer player, Ask ask) {
        Economy economy = Economy.of(player.server);
        Economy.Answer answer = switch (ask.action) {
            case LIST -> economy.list(player, ask.first);
            case TAKE -> economy.take(player, (int) ask.first);
            default -> null;
        };
        boolean own = ask.second >= 10;
        int order = (int) Math.floorMod(ask.second, 10) % Economy.Order.values().length;
        List<Economy.Listing> all = economy.listings(player, own, Economy.Order.values()[order]);
        int pages = Math.max(1, (all.size() + MARKET_ROWS - 1) / MARKET_ROWS), page = ask.action == Action.SHOW ? (int) Math.max(0, Math.min(pages - 1, ask.first)) : 0;
        List<Offer> offers = all.stream().skip((long) page * MARKET_ROWS).limit(MARKET_ROWS)
                .map(listing -> new Offer(listing.id(), listing.stack().copy(), listing.sellerName(), listing.price(), listing.seller().equals(player.getUUID()), !listing.open())).toList();
        return new Market(economy.money(player), page, pages, own, order, offers, text(answer));
    }

    private static Component text(@Nullable Economy.Answer answer) {
        return answer == null ? CommonComponents.EMPTY : answer.message();
    }

    /** The picture of each page in the tabs. */
    public static ItemStack icon(Page page) {
        return new ItemStack(switch (page) {
            case JOBS -> Items.IRON_PICKAXE;
            case FACTION -> Items.SHIELD;
            case SHOP -> Items.EMERALD;
            case MARKET -> Items.CHEST;
            case CLICKER -> Items.GOLD_NUGGET;
            case QUESTS -> Items.WRITABLE_BOOK;
            case PASS -> Items.NETHER_STAR;
            case RANKING -> Items.GOLDEN_HELMET;
            case ALIGNMENT -> net.mew.repalamod.registry.ModItems.ORDER_VS_CHAOS_BOOK.get();
            case TRIXIUM -> net.mew.repalamod.registry.ModItems.TRIXIUM.get();
            case GUIDE -> Items.BOOK;
        });
    }
}
