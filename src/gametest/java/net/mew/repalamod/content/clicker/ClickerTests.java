package net.mew.repalamod.content.clicker;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.clicker.Clicker.Machine;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.hub.Hub.Page;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class ClickerTests {
    private static final long DAY = 24L * 60 * 60 * 1000, START = 20_000 * DAY;

    @GameTest(template = "empty")
    public static void theServerCountsTheClicks(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "clicker"));
        CompoundTag tag = new CompoundTag();
        Clicker clicker = new Clicker();
        clicker.answer(player, ask(Action.SHOW, 0), START);
        double got = clicker.answer(player, ask(Action.CLICK, 1_000_000), START + 1000).nuggets();
        check(got <= 30, "a cheating client got " + got);
        check(clicker.answer(player, ask(Action.CLICK, -50), START + 1000).nuggets() == got, "negative clicks");
        long now = START + 1000;
        for (int i = 0; i < 20; i++) clicker.answer(player, ask(Action.CLICK, 15), now += 1000);
        var view = clicker.answer(player, ask(Action.BUY, Machine.PICKAXE.ordinal()), now);
        check(view.owned()[0] == 1 && view.perSecond() == 0.2, "no pickaxe");
        view = clicker.answer(player, ask(Action.BUY, Machine.PORTAL.ordinal()), now);
        check(view.owned()[Machine.PORTAL.ordinal()] == 0 && !view.message().getString().isEmpty(), "a portal for nothing");
        double before = view.nuggets();
        view = clicker.answer(player, ask(Action.SHOW, 0), now + 30 * DAY);
        check(Math.abs(view.nuggets() - before - 2 * 60 * 60 * 0.2) < 1, "while away: " + (view.nuggets() - before));

        // rich, the money of a day stays small
        clicker.save(tag);
        CompoundTag game = tag.getList("Games", 10).getCompound(0);
        game.putDouble("Nuggets", 1e12);
        Clicker rich = Clicker.load(tag);
        Economy economy = Economy.of(player.server);
        long money = economy.money(player);
        now += 30 * DAY;
        for (int i = 0; i < 3; i++) rich.answer(player, ask(Action.SELL, 0), now);
        check(economy.money(player) == money + Clicker.DAILY, "money: " + (economy.money(player) - money));
        rich.answer(player, ask(Action.SELL, 0), now + DAY);
        check(economy.money(player) == money + 2 * Clicker.DAILY, "nothing the next day");
        helper.succeed();
    }

    /** The gloves of the older versions are upgrades now; upgrades ask for buildings, and the shop is never free. */
    @GameTest(template = "empty")
    public static void upgradesAndShop(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "clicker"));
        Clicker first = new Clicker();
        first.answer(player, ask(Action.SHOW, 0), START);
        CompoundTag tag = first.save(new CompoundTag()), game = tag.getList("Games", 10).getCompound(0);
        game.putInt("Glove", 3);
        game.remove("Upgrades");
        game.putIntArray("Owned", new int[] {10, 1, 0, 0, 0, 0, 0, 0});
        game.putDouble("Nuggets", 5e6);
        Clicker clicker = Clicker.load(tag);
        var view = clicker.answer(player, ask(Action.SHOW, 0), START);
        check(view.owned().length == Machine.values().length && view.owned()[0] == 10 && view.upgrades().cardinality() == 3, "the older game: " + view.upgrades());
        check(Math.abs(view.perClick() - 8 - view.perSecond() * 0.02) < 1e-6, "three gloves give " + view.perClick());
        int pick = number("building_0_0"), more = number("building_0_1");
        double making = view.perSecond(Machine.PICKAXE);
        view = clicker.answer(player, new Ask(Page.CLICKER, Action.BUY, "", pick, 1), START);
        check(view.upgrades().get(pick) && Math.abs(view.perSecond(Machine.PICKAXE) - 2 * making) < 1e-6, "not doubled");
        double left = view.nuggets();
        view = clicker.answer(player, new Ask(Page.CLICKER, Action.BUY, "", more, 1), START);
        check(!view.upgrades().get(more) && view.nuggets() == left, "25 pickaxes are needed");
        check(Upgrade.ALL.stream().map(Upgrade::id).distinct().count() == Upgrade.ALL.size(), "two upgrades with one name");

        check(view.offers().size() == ClickerShop.ALL && view.offers().stream().allMatch(offer -> offer.price() >= 6 * 60 * 20 && offer.left() > 0), "the offers: " + view.offers());
        int place = ClickerShop.WEEKLY;
        var offer = view.offers().get(place);
        for (int i = 0; i < 10; i++) view = clicker.answer(player, new Ask(Page.CLICKER, Action.BUY, "", place, 2), START);
        check(view.offers().get(place).left() == 0 && player.getInventory().countItem(offer.stack().getItem()) == offer.left() * offer.stack().getCount(), "sold: " + player.getInventory().countItem(offer.stack().getItem()));
        view = Clicker.load(clicker.save(new CompoundTag())).answer(player, ask(Action.SHOW, 0), START);
        check(view.offers().get(place).left() == 0 && view.upgrades().get(pick), "not saved");
        int bottle = ClickerShop.JOBS;
        for (int i = 0; i < 5; i++) clicker.answer(player, new Ask(Page.CLICKER, Action.BUY, "", bottle, 2), START);
        check(player.getInventory().countItem(net.mew.repalamod.registry.ModItems.MINER_XP_BOTTLE.get()) == 2, "the bottles of the jobs");
        check(clicker.answer(player, ask(Action.SHOW, 0), START + DAY).offers().subList(0, ClickerShop.JOBS).stream().allMatch(each -> each.left() > 0), "the shelf of the next day");
        view = clicker.answer(player, new Ask(Page.CLICKER, Action.LIST, "", 1, 3), START + DAY);
        check(view.skin() == 1 && view.color() == 3, "the choices");
        check(clicker.answer(player, new Ask(Page.CLICKER, Action.LIST, "", 6, 3), START + DAY).skin() == 1, "a skin without the building");
        helper.succeed();
    }

    private static int number(String id) {
        for (int i = 0; i < Upgrade.ALL.size(); i++) if (Upgrade.ALL.get(i).id().equals(id)) return i;
        throw new GameTestAssertException("no upgrade " + id);
    }

    private static Ask ask(Action action, long first) {
        return new Ask(Page.CLICKER, action, "", first, 0);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
