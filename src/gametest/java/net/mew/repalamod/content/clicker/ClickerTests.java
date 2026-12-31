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

    private static Ask ask(Action action, long first) {
        return new Ask(Page.CLICKER, action, "", first, 0);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
