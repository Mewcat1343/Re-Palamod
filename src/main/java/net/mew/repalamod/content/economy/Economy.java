package net.mew.repalamod.content.economy;

import net.mew.repalamod.content.expedition.Expeditions;
import net.mew.repalamod.content.travel.Combat;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The money of every player and what they sell to each other, saved with the world so that a seller is paid while away.
 * Each action checks its own rules and returns the message to show.
 */
public final class Economy extends SavedData {
    public static final long FIRST_MONEY = 250, MAX_MONEY = 1_000_000_000_000L, MAX_PRICE = 1_000_000_000L;
    public static final int MAX_LISTINGS = 8, TAX_PERCENT = 5;
    private static final long LISTING_TIME = 7L * 24 * 60 * 60 * 1000;
    private static final String FILE = "repalamod_economy";

    public record Answer(boolean ok, Component message) {}

    /** {@code until} is a real date, in milliseconds: afterwards only the seller sees it, to take it back. */
    public record Listing(int id, UUID seller, String sellerName, ItemStack stack, long price, long until) {
        public boolean open() {
            return System.currentTimeMillis() < until;
        }
    }

    private record Account(String name, long money) {}

    private final MinecraftServer server;
    private final Map<UUID, Account> accounts = new HashMap<>();
    private final List<Listing> listings = new ArrayList<>();
    private int nextId = 1;

    private Economy(MinecraftServer server) {
        this.server = server;
    }

    public static Economy of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(tag -> load(server, tag), () -> new Economy(server), FILE);
    }

    public static boolean on() {
        return Profiles.server().is(Toggle.ECONOMY);
    }

    // --- Money -------------------------------------------------------------------------------------------------------

    public long money(Player player) {
        Account account = accounts.get(player.getUUID());
        return account == null ? FIRST_MONEY : account.money;
    }

    /** False, and nothing changes, when it would go below zero. */
    public boolean change(Player player, long amount) {
        long after = money(player) + amount;
        if (after < 0) return false;
        accounts.put(player.getUUID(), new Account(player.getGameProfile().getName(), Math.min(MAX_MONEY, after)));
        setDirty();
        return true;
    }

    /** Pay for some work, told in the action bar. */
    public static void reward(ServerPlayer player, long amount) {
        if (!on() || amount <= 0) return;
        of(player.server).change(player, amount);
        player.displayClientMessage(Component.translatable("economy.repalamod.reward", text(amount)).withStyle(ChatFormatting.GREEN), true);
    }

    public static MutableComponent text(long amount) {
        return Component.literal(String.format(java.util.Locale.ROOT, "%,d", amount).replace(',', ' ') + " $");
    }

    public Answer pay(ServerPlayer from, ServerPlayer to, long amount) {
        if (from == to) return no("self");
        if (amount < 1) return no("amount");
        if (!change(from, -amount)) return no("too_poor");
        change(to, amount);
        to.sendSystemMessage(Component.translatable("economy.repalamod.received", text(amount), from.getDisplayName()).withStyle(ChatFormatting.GREEN));
        return yes("paid", text(amount), to.getDisplayName());
    }

    /** Names and fortunes, the richest first. */
    public List<Map.Entry<String, Long>> richest(int count) {
        return accounts.values().stream().sorted(Comparator.comparingLong(Account::money).reversed()).limit(count).map(account -> Map.entry(account.name, account.money)).toList();
    }

    // --- The shop ----------------------------------------------------------------------------------------------------

    public Answer buy(ServerPlayer player, ShopStock.Entry entry, int count) {
        if (entry.buy() <= 0 || count < 1 || count > 64 * 9) return no("not_sold");
        if (!change(player, -entry.buy() * count)) return no("too_poor");
        for (int left = count; left > 0; left -= entry.item().getMaxStackSize()) give(player, new ItemStack(entry.item(), Math.min(left, entry.item().getMaxStackSize())));
        return yes("bought", count, entry.item().getDescription(), text(entry.buy() * count));
    }

    /** Only plain items: a named, enchanted or worn one is not taken for the price of a new one. */
    public Answer sell(ServerPlayer player, ShopStock.Entry entry, int most) {
        long price = entry.sellNow();
        if (price <= 0 || most < 1) return no("not_bought");
        int sold = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (sold >= most || !stack.is(entry.item()) || stack.hasTag()) continue;
            int taken = Math.min(most - sold, stack.getCount());
            stack.shrink(taken);
            sold += taken;
        }
        if (sold == 0) return no("nothing_to_sell", entry.item().getDescription());
        change(player, price * sold);
        return yes("sold", sold, entry.item().getDescription(), text(price * sold));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    // --- The market --------------------------------------------------------------------------------------------------

    public enum Order { RECENT, CHEAPEST, NAME }

    public List<Listing> listings(ServerPlayer viewer, boolean own, Order order) {
        Predicate<Listing> shown = own ? listing -> listing.seller.equals(viewer.getUUID()) : Listing::open;
        Comparator<Listing> sorted = switch (order) {
            case RECENT -> Comparator.comparingInt(Listing::id).reversed();
            case CHEAPEST -> Comparator.comparingDouble(listing -> (double) listing.price / listing.stack.getCount());
            case NAME -> Comparator.comparing(listing -> listing.stack.getDescriptionId());
        };
        return listings.stream().filter(shown).sorted(sorted).toList();
    }

    /** Nobody puts their armour out of reach just before they lose it. */
    private static boolean busy(ServerPlayer player) {
        return Combat.fights(player) || Expeditions.of(player) != null;
    }

    @Nullable
    private Listing listing(int id) {
        return listings.stream().filter(listing -> listing.id == id).findFirst().orElse(null);
    }

    /** Puts the whole stack in the main hand on sale. */
    public Answer list(ServerPlayer player, long price) {
        if (busy(player)) return no("busy");
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty()) return no("empty_hand");
        if (price < 1 || price > MAX_PRICE) return no("amount");
        if (listings.stream().filter(listing -> listing.seller.equals(player.getUUID())).count() >= MAX_LISTINGS) return no("too_many", MAX_LISTINGS);
        listings.add(new Listing(nextId++, player.getUUID(), player.getGameProfile().getName(), held.copy(), price, System.currentTimeMillis() + LISTING_TIME));
        Answer answer = yes("listed", held.getCount(), held.getHoverName(), text(price));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        setDirty();
        return answer;
    }

    /** Another player's listing is paid; one's own comes back for free. */
    public Answer take(ServerPlayer player, int id) {
        Listing listing = listing(id);
        if (listing == null) return no("gone");
        boolean own = listing.seller.equals(player.getUUID());
        if (!own) {
            if (!listing.open()) return no("gone");
            if (!change(player, -listing.price)) return no("too_poor");
            long earned = listing.price - listing.price * TAX_PERCENT / 100;
            Account seller = accounts.get(listing.seller);
            accounts.put(listing.seller, new Account(listing.sellerName, Math.min(MAX_MONEY, (seller == null ? FIRST_MONEY : seller.money) + earned)));
            ServerPlayer there = server.getPlayerList().getPlayer(listing.seller);
            if (there != null) {
                there.sendSystemMessage(Component.translatable("economy.repalamod.your_sale", listing.stack.getCount(), listing.stack.getHoverName(), player.getDisplayName(), text(earned)).withStyle(ChatFormatting.GREEN));
            }
        }
        listings.remove(listing);
        setDirty();
        Answer answer = own ? yes("taken_back", listing.stack.getHoverName()) : yes("bought", listing.stack.getCount(), listing.stack.getHoverName(), text(listing.price));
        give(player, listing.stack.copy());
        return answer;
    }

    // --- Answers and file ---------------------------------------------------------------------------------------------

    static Answer yes(String key, Object... values) {
        return new Answer(true, Component.translatable("economy.repalamod." + key, values).withStyle(ChatFormatting.GREEN));
    }

    static Answer no(String key, Object... values) {
        return new Answer(false, Component.translatable("economy.repalamod." + key, values).withStyle(ChatFormatting.RED));
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag accountList = new ListTag(), listingList = new ListTag();
        accounts.forEach((id, account) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putString("Name", account.name);
            saved.putLong("Money", account.money);
            accountList.add(saved);
        });
        for (Listing listing : listings) {
            CompoundTag saved = new CompoundTag();
            saved.putInt("Id", listing.id);
            saved.putUUID("Seller", listing.seller);
            saved.putString("Name", listing.sellerName);
            saved.put("Item", listing.stack.save(new CompoundTag()));
            saved.putLong("Price", listing.price);
            saved.putLong("Until", listing.until);
            listingList.add(saved);
        }
        tag.put("Accounts", accountList);
        tag.put("Listings", listingList);
        tag.putInt("NextId", nextId);
        return tag;
    }

    public static Economy load(MinecraftServer server, CompoundTag tag) {
        Economy economy = new Economy(server);
        for (Tag entry : tag.getList("Accounts", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            economy.accounts.put(saved.getUUID("Player"), new Account(saved.getString("Name"), saved.getLong("Money")));
        }
        for (Tag entry : tag.getList("Listings", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            ItemStack stack = ItemStack.of(saved.getCompound("Item"));
            // an item of a mod that is gone
            if (!stack.isEmpty()) economy.listings.add(new Listing(saved.getInt("Id"), saved.getUUID("Seller"), saved.getString("Name"), stack, saved.getLong("Price"), saved.getLong("Until")));
        }
        economy.nextId = Math.max(1, tag.getInt("NextId"));
        return economy;
    }
}
