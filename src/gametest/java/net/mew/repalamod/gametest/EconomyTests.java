package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.economy.Bounties;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.economy.Economy.Listing;
import net.mew.repalamod.content.economy.ShopStock;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/** The shop, the market and the money. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class EconomyTests {
    private static ServerPlayer player(GameTestHelper helper, String name) {
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    private static ShopStock.Entry entry(Item item) {
        return ShopStock.categories().stream().flatMap(category -> category.entries().stream()).filter(entry -> entry.item() == item).findFirst().orElseThrow();
    }

    @GameTest(template = "empty")
    public static void theShopCountsRight(GameTestHelper helper) {
        ServerPlayer player = player(helper, "buyer");
        Economy economy = Economy.of(player.server);
        check(economy.money(player) == Economy.FIRST_MONEY, "first money " + economy.money(player));
        ShopStock.Entry diamond = entry(Items.DIAMOND), iron = entry(Items.IRON_INGOT);
        check(!economy.buy(player, diamond, 1).ok() && player.getInventory().isEmpty(), "bought without money");
        economy.change(player, 1000 - economy.money(player));
        check(economy.buy(player, iron, 16).ok() && economy.money(player) == 1000 - 16 * iron.buy() && player.getInventory().countItem(Items.IRON_INGOT) == 16, "16 ingots: " + economy.money(player));
        check(!economy.buy(player, iron, -5).ok() && !economy.sell(player, iron, -5).ok(), "negative count");
        ItemStack named = new ItemStack(Items.IRON_INGOT, 3).setHoverName(Component.literal("Precious"));
        player.getInventory().add(named);
        long before = economy.money(player);
        check(economy.sell(player, iron, 64).ok() && economy.money(player) == before + 16 * iron.sellNow(), "sale: " + economy.money(player));
        check(player.getInventory().countItem(Items.IRON_INGOT) == 3, "a named item was sold");
        check(!economy.sell(player, iron, 64).ok(), "sold twice");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBountyGoesToTheWinner(GameTestHelper helper) {
        ServerPlayer rich = player(helper, "rich"), wanted = player(helper, "wanted"), hunter = player(helper, "hunter");
        Economy economy = Economy.of(rich.server);
        Bounties bounties = Bounties.of(rich.server);
        economy.change(rich, 1000 - economy.money(rich));
        check(!bounties.place(rich, rich, 200).ok() && !bounties.place(rich, wanted, 99).ok() && !bounties.place(rich, wanted, 5000).ok() && economy.money(rich) == 1000, "wrong bounty taken");
        check(bounties.place(rich, wanted, 200).ok() && bounties.place(rich, wanted, 300).ok() && economy.money(rich) == 500 && bounties.price(wanted) == 500, "price " + bounties.price(wanted));
        check(Bounties.load(bounties.save(new CompoundTag())).price(wanted) == 500, "not saved");
        // a fall after a hit still counts for the attacker
        long before = economy.money(hunter);
        wanted.setLastHurtByPlayer(hunter);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(wanted, wanted.damageSources().fall()));
        check(economy.money(hunter) == before + 500 && bounties.price(wanted) == 0, "paid " + (economy.money(hunter) - before));
        helper.succeed();
    }

    /** Emeralds from the shop, spent with a villager at the lowest price: the shop must not pay more for the goods. */
    @GameTest(template = "empty")
    public static void villagersMakeNobodyRich(GameTestHelper helper) {
        long emerald = entry(Items.EMERALD).buy();
        Map<Item, Long> paid = new HashMap<>();
        for (var category : ShopStock.categories()) for (var each : category.entries()) paid.put(each.item(), each.sellNow());
        var trader = net.minecraft.world.entity.EntityType.VILLAGER.create(helper.getLevel());
        int own = 0;
        List<net.minecraft.world.entity.npc.VillagerTrades.ItemListing> all = new ArrayList<>();
        net.minecraft.world.entity.npc.VillagerTrades.TRADES.values().forEach(levels -> levels.values().forEach(listings -> all.addAll(List.of(listings))));
        net.minecraft.world.entity.npc.VillagerTrades.WANDERING_TRADER_TRADES.values().forEach(listings -> all.addAll(List.of(listings)));
        for (var listing : all) {
            if (!(listing instanceof net.minecraftforge.common.BasicItemListing)) continue;
            var offer = listing.getOffer(trader, helper.getLevel().random);
            check(offer != null && !offer.getBaseCostA().isEmpty() && !offer.getResult().isEmpty(), "empty trade");
            own++;
            long worth = paid.getOrDefault(offer.getResult().getItem(), 0L) * offer.getResult().getCount();
            if (offer.getBaseCostA().is(Items.EMERALD)) check(worth <= emerald, offer.getResult() + " sells for " + worth);
            else check(offer.getResult().getCount() * entry(Items.EMERALD).sellNow() <= Math.max(1, paid.getOrDefault(offer.getBaseCostA().getItem(), 0L)) * offer.getBaseCostA().getCount(), offer.getBaseCostA() + " pays more than the shop");
        }
        // without the potion of the cleric, which needs the corruption
        check(own == 3 * 3 + 3 + 9, "trades: " + own);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theMarketMovesItemsAndMoney(GameTestHelper helper) {
        ServerPlayer seller = player(helper, "seller"), buyer = player(helper, "buyer");
        Economy economy = Economy.of(seller.server);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 5);
        check(!economy.list(seller, 100).ok(), "an empty hand on sale");
        seller.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        check(!economy.list(seller, 0).ok() && !economy.list(seller, -1).ok() && economy.list(seller, 1000).ok() && seller.getMainHandItem().isEmpty(), "not listed");
        Listing listing = economy.listings(seller, true, Economy.Order.RECENT).get(0);
        check(!economy.take(buyer, listing.id()).ok(), "bought without money");
        economy.change(buyer, 1000);
        long before = economy.money(seller);
        check(economy.take(buyer, listing.id()).ok() && ItemStack.matches(buyer.getInventory().getItem(0), sword), "wrong item " + buyer.getInventory().getItem(0));
        check(economy.money(buyer) == Economy.FIRST_MONEY && economy.money(seller) == before + 950, "money " + economy.money(buyer) + " " + economy.money(seller));
        check(!economy.take(buyer, listing.id()).ok(), "bought twice");
        for (int i = 0; i < Economy.MAX_LISTINGS + 1; i++) {
            seller.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, i + 1));
            check(economy.list(seller, 10).ok() == i < Economy.MAX_LISTINGS, "listing " + i);
        }
        seller.getInventory().clearContent();
        Economy copy = Economy.load(seller.server, economy.save(new CompoundTag()));
        List<Listing> kept = copy.listings(seller, true, Economy.Order.RECENT);
        check(kept.size() == Economy.MAX_LISTINGS && copy.money(seller) == economy.money(seller), "not saved: " + kept.size());
        for (Listing own : economy.listings(seller, true, Economy.Order.RECENT)) check(economy.take(seller, own.id()).ok(), "not given back");
        check(seller.getInventory().countItem(Items.DIRT) == 36 && economy.money(seller) == before + 950, "dirt " + seller.getInventory().countItem(Items.DIRT));
        helper.succeed();
    }

    /** Buying the ingredients, crafting or smelting, and selling the result must never pay. */
    @GameTest(template = "empty")
    public static void noEndlessMoney(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Map<Item, Double> cost = new HashMap<>();
        List<ShopStock.Entry> entries = ShopStock.categories().stream().flatMap(category -> category.entries().stream()).toList();
        check(entries.size() > 120, "shop of " + entries.size());
        for (ShopStock.Entry entry : entries) if (entry.buy() > 0) cost.put(entry.item(), (double) entry.buy());
        List<Recipe<?>> recipes = Stream.of(RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING, RecipeType.STONECUTTING, RecipeType.SMITHING)
                .<Recipe<?>>flatMap(type -> helper.getLevel().getRecipeManager().getRecipes().stream().filter(recipe -> recipe.getType() == type)).toList();
        for (int turn = 0; turn < 12; turn++) {
            for (Recipe<?> recipe : recipes) {
                ItemStack result = recipe.getResultItem(registries);
                if (result.isEmpty() || recipe.isSpecial()) continue;
                double total = 0;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    if (ingredient.isEmpty()) continue;
                    total += Stream.of(ingredient.getItems()).mapToDouble(stack -> cost.getOrDefault(stack.getItem(), Double.POSITIVE_INFINITY)).min().orElse(Double.POSITIVE_INFINITY);
                }
                if (recipe.getIngredients().isEmpty()) continue;
                cost.merge(result.getItem(), total / result.getCount(), Math::min);
            }
        }
        List<String> bad = new ArrayList<>();
        for (ShopStock.Entry entry : entries) {
            if (entry.sell() > cost.getOrDefault(entry.item(), Double.POSITIVE_INFINITY)) bad.add(entry.item() + " made for " + cost.get(entry.item()) + " sold " + entry.sell());
        }
        check(bad.isEmpty(), String.join(", ", bad));
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
