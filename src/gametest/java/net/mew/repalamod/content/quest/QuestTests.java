package net.mew.repalamod.content.quest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.hub.Hub.Page;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.stream.Stream;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class QuestTests {
    private static final long NOON = Quests.DAY / 2;

    @GameTest(template = "empty")
    public static void threeQuestsADay(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "quester"));
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(player.server, connection, player);
        Economy economy = Economy.of(player.server);
        Quests quests = new Quests();
        long today = Quests.now() / Quests.DAY;
        var first = quests.answer(player, ask(Action.SHOW, 0), today * Quests.DAY + NOON);
        check(first.quests().size() == 3 && first.quests().stream().map(quest -> quest.kind().job).distinct().count() == 3, "three quests of three jobs: " + first.quests());
        check(first.left() == NOON / 1000, "time left: " + first.left());
        long money = economy.money(player);
        check(quests.answer(player, ask(Action.TAKE, 0), today * Quests.DAY + NOON).quests().stream().noneMatch(Quests.Quest::paid) && economy.money(player) == money, "paid for nothing");
        check(!quests.answer(player, ask(Action.TAKE, Quests.COUNT), today * Quests.DAY + NOON).boxTaken(), "box for nothing");

        for (int day = 0; day < 8; day++) {
            long now = (today + day) * Quests.DAY + NOON;
            work(quests, player, now);
            if (day == 1) quests = Quests.load(quests.save(new CompoundTag())); // the game is closed in the middle of a day
            money = economy.money(player);
            for (int i = 0; i < Quests.COUNT; i++) {
                quests.answer(player, ask(Action.TAKE, i), now);
                long once = economy.money(player);
                quests.answer(player, ask(Action.TAKE, i), now);
                check(economy.money(player) == once, "quest " + i + " paid twice");
            }
            // the levels of the jobs may add to it
            check(economy.money(player) >= money + 1050, "day " + day + " paid " + (economy.money(player) - money));
            var view = quests.answer(player, ask(Action.TAKE, Quests.COUNT), now);
            check(view.boxTaken() && view.streak() == day + 1, "day " + day + ": " + view.streak());
            check(quests.answer(player, ask(Action.TAKE, Quests.COUNT), now).streak() == day + 1, "box twice");
        }
        check(player.getInventory().items.stream().anyMatch(stack -> stack.is(net.mew.repalamod.registry.ModItems.LEGENDARY_STONE_RANDOM.get())), "no stone after a week");
        check(quests.answer(player, ask(Action.SHOW, 0), (today + 10) * Quests.DAY).streak() == 0, "a missed day keeps the streak");
        check(new Ranking.View(0, java.util.List.of(), 0, ItemStack.EMPTY.getHoverName()).lines().isEmpty(), "view");
        for (var board : Ranking.Board.values()) check(Ranking.of(player.server).view(player, board.ordinal()).board() == board.ordinal(), "board " + board);
        var days = Ranking.of(player.server).view(player, Ranking.Board.QUESTS.ordinal());
        check(days.own() == 1 && days.lines().get(0).name().equals("quester"), "not in the ranking: " + days);
        helper.succeed();
    }

    /** What is given leaves the bag and counts, blocks for nine, and each reward comes once. */
    @GameTest(template = "empty")
    public static void trixiumIsGivenAndPaidOnce(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "giver"));
        var trixium = new Trixium();
        var item = net.mew.repalamod.registry.ModItems.TRIXIUM.get();
        var block = net.mew.repalamod.registry.ModBlocks.TRIXIUM_BLOCK.get().asItem();
        check(trixium.answer(player, give(0, 64)).own() == 0, "something given out of nothing");
        player.getInventory().add(new ItemStack(item, 40));
        player.getInventory().add(new ItemStack(block, 10));
        check(trixium.answer(player, ask(Action.TAKE, 0)).claimed() == 0, "a reward before its amount");
        check(trixium.answer(player, give(0, 30)).own() == 30 && player.getInventory().countItem(item) == 10, "30 were not taken");
        check(trixium.answer(player, give(0, -5)).own() == 30 && trixium.answer(player, give(0, Long.MAX_VALUE)).own() == 40, "odd counts");
        check(trixium.answer(player, give(1, 64)).own() == 130 && player.getInventory().isEmpty(), "ten blocks are not ninety");
        var view = trixium.answer(player, ask(Action.TAKE, 0));
        ItemStack gift = Trixium.REWARDS.get(0).stacks().get(0);
        check(view.claimed() == 1 && view.place() == 1 && view.players().get(0).name().equals("giver"), "the reward: " + view);
        trixium = Trixium.load(trixium.save(new CompoundTag()));
        trixium.answer(player, ask(Action.TAKE, 0));
        check(player.getInventory().countItem(gift.getItem()) == gift.getCount() && trixium.amount(player.getUUID()) == 130, "the reward twice, or not saved");
        for (int i = 1; i < Trixium.REWARDS.size(); i++) check(Trixium.REWARDS.get(i).amount() > Trixium.REWARDS.get(i - 1).amount(), "the amounts do not go up");
        helper.succeed();
    }

    private static Ask give(int kind, long most) {
        return new Ask(Page.TRIXIUM, Action.SELL, "", kind, most);
    }

    @GameTest(template = "empty")
    public static void thePassGivesOnceAndEndsWithTheMonth(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "climber"));
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(player.server, connection, player);
        Economy economy = Economy.of(player.server);
        SeasonPass pass = new SeasonPass();
        long day = java.time.LocalDate.of(2027, 2, 27).toEpochDay() * Quests.DAY + NOON;
        var view = pass.answer(player, ask(Action.TAKE, 0), day);
        check(view.gifts().size() == SeasonPass.MOST && view.gifts().stream().noneMatch(gift -> gift.item().isEmpty()) && view.days() == 2, "gifts " + view.gifts().size() + ", days " + view.days());
        check(view.taken() == 0 && player.getInventory().isEmpty() && !view.ready(), "a gift for nothing");
        pass.add(player, 3 * SeasonPass.STEP + 5, day);
        pass = SeasonPass.load(pass.save(new CompoundTag()));
        long money = economy.money(player);
        check(pass.answer(player, ask(Action.SHOW, 0), day).ready(), "nothing ready after three steps");
        view = pass.answer(player, ask(Action.TAKE, 0), day);
        check(view.taken() == 0b111 && !view.ready() && economy.money(player) == money + 250, "three gifts: " + view.taken() + ", money " + (economy.money(player) - money));
        int items = player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
        pass.answer(player, ask(Action.TAKE, 0), day);
        check(player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() == items && economy.money(player) == money + 250, "given twice");
        pass.add(player, 1_000_000, day);
        check(pass.answer(player, ask(Action.TAKE, 0), day).taken() == (1 << SeasonPass.MOST) - 1, "not all of them");
        view = pass.answer(player, ask(Action.SHOW, 0), day + 2 * Quests.DAY);
        check(view.points() == 0 && view.taken() == 0 && view.days() == 31, "March goes on with February: " + view.points());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theQuestPotionCountsTwice(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "drinker"));
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(player.server, connection, player);
        Quests quests = Quests.of(player.server);
        var quest = quests.answer(player, ask(Action.SHOW, 0), Quests.now()).quests().get(0);
        Object what = wanted(quest.kind());
        Missions.count(player, what);
        check(quests.answer(player, ask(Action.SHOW, 0), Quests.now()).quests().get(0).done() == 1, "one step");
        net.mew.repalamod.content.consumable.QuestBoost.give(player);
        Missions.count(player, what);
        int done = quests.answer(player, ask(Action.SHOW, 0), Quests.now()).quests().get(0).done();
        check(done == Math.min(3, quest.goal()), "boosted: " + done);
        helper.succeed();
    }

    private static Object wanted(Mission kind) {
        return Stream.concat(Stream.concat(BuiltInRegistries.BLOCK.stream().map(Block::defaultBlockState), BuiltInRegistries.ENTITY_TYPE.stream()), Stream.of(Mission.values()))
                .filter(kind::counts).findFirst().orElseThrow(() -> new GameTestAssertException("nothing counts for " + kind));
    }

    private static void work(Quests quests, ServerPlayer player, long now) {
        for (var quest : quests.answer(player, ask(Action.SHOW, 0), now).quests()) {
            Object what = wanted(quest.kind());
            for (int i = 0; i < quest.goal() + 2; i++) quests.count(player, what, now);
        }
        check(quests.answer(player, ask(Action.SHOW, 0), now).quests().stream().allMatch(quest -> quest.done() == quest.goal()), "not all done");
    }

    private static Ask ask(Action action, long first) {
        return new Ask(Page.QUESTS, action, "", first, 0);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
