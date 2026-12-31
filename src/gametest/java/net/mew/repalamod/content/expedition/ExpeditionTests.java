package net.mew.repalamod.content.expedition;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.backpack.BackpackContainer;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Click;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.LobbyClick;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** In the package of the expeditions, to follow a run from the inside. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class ExpeditionTests {
    /** From the first wave to the guardian and back home, whatever the rooms drawn. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void wholeExpedition(GameTestHelper helper) {
        ServerPlayer player = join(helper);
        Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
        player.teleportTo(home.x, home.y, home.z);
        player.getInventory().add(new ItemStack(ModItems.DUNGEON_LEATHER_BACKPACK.get()));
        ExpeditionRun run = Expeditions.start(List.of(player), BossKind.MANELIOS, 2);
        check(ExpeditionWorld.is(player.level()) && Expeditions.of(player) == run, "not sent");
        check(run.room().floor().distToCenterSqr(player.position()) < 200, "far from the room: " + player.position());
        check(level(player).getBlockState(run.room().floor().offset(12, 2, 0)).is(Blocks.IRON_BARS), "the door is open");
        helper.onEachTick(() -> {
            if (run.isOver()) return;
            for (int i = 0; i < 6 && run.phase() != ExpeditionRun.Phase.END; i++) {
                run.tick();
                act(run, player);
            }
            if (run.phase() == ExpeditionRun.Phase.END) for (int i = 0; i < 100 && !run.isOver(); i++) run.tick();
        });
        helper.succeedWhen(() -> {
            check(run.isOver(), "at " + run.rooms() + " " + run.phase());
            check(run.total == 6 && run.rooms().size() == 6 && run.rooms().get(0) == RoomKind.CLASSIC && run.rooms().get(5) == RoomKind.BOSS, "rooms " + run.rooms());
            check(player.level() == helper.getLevel() && player.position().distanceTo(home) < 1, "not at home: " + player.position());
            check(Expeditions.best(player, BossKind.MANELIOS, 2) >= 0 && Expeditions.best(player, BossKind.NIMBRIA, 2) < 0, "not recorded");
            check(BackpackContainer.read(player.getInventory().items.stream().filter(stack -> stack.is(ModItems.DUNGEON_LEATHER_BACKPACK.get())).findFirst().orElseThrow()).stream().anyMatch(stack -> !stack.isEmpty()), "no prize in the bag");
            check(player.getAdvancements().getOrStartProgress(player.server.getAdvancements().getAdvancement(RepalamodMod.id("expedition"))).isDone(), "no advancement");
            player.server.getPlayerList().remove(player);
        });
    }

    private static ServerLevel level(ServerPlayer player) {
        return player.serverLevel();
    }

    /** What a perfect player would do. */
    private static void act(ExpeditionRun run, ServerPlayer player) {
        switch (run.phase()) {
            case ENTER -> {
                Vec3 middle = run.room().middle();
                if (run.rooms().size() > 1) player.teleportTo(middle.x - 6, middle.y, middle.z);
            }
            case PLAY -> {
                if (run.puzzle() != null) solve(run, player);
                else if (run.room().kind() == RoomKind.BOOST) run.pick(player, ExpeditionNetwork.OfferKind.BOOSTS, 1);
                else for (Mob mob : level(player).getEntitiesOfClass(Mob.class, run.room().inside())) if (run.isFoe(mob)) mob.setHealth(0);
            }
            case CHOICE -> {
                if (run.chestPlace() != null) run.click(player, run.chestPlace());
                run.pick(player, ExpeditionNetwork.OfferKind.SHOP, 0);
                run.pick(player, ExpeditionNetwork.OfferKind.ROOMS, run.choices().size() - 1);
            }
            case END -> {}
        }
    }

    private static void solve(ExpeditionRun run, ServerPlayer player) {
        if (run.puzzle() instanceof Puzzle.Tones tones) {
            for (int i = 0; i < 400; i++) tones.tick();
            // the tune starts again by itself: wait for its end
            for (int note : List.copyOf(tones.tune())) run.click(player, tones.place(note));
        } else if (run.puzzle() instanceof Puzzle.Lamps lamps) {
            for (int press : solution(lamps)) if (run.puzzle() != null) run.click(player, lamps.place(press));
        }
    }

    private static List<Integer> solution(Puzzle.Lamps lamps) {
        for (int presses = 0; presses < 512; presses++) {
            boolean solved = true;
            for (int j = 0; j < 9 && solved; j++) {
                boolean lit = lamps.lit(j);
                for (int i = 0; i < 9; i++) if ((presses >> i & 1) == 1 && Math.abs(i % 3 - j % 3) + Math.abs(i / 3 - j / 3) <= 1) lit = !lit;
                solved = lit;
            }
            if (!solved) continue;
            int found = presses;
            return java.util.stream.IntStream.range(0, 9).filter(i -> (found >> i & 1) == 1).boxed().toList();
        }
        throw new GameTestAssertException("no solution");
    }

    @GameTest(template = "empty")
    public static void puzzlesHaveASolution(GameTestHelper helper) {
        BlockPos floor = helper.absolutePos(new BlockPos(4, 1, 4));
        for (int seed = 0; seed < 40; seed++) {
            Puzzle.Lamps lamps = new Puzzle.Lamps(helper.getLevel(), floor, RandomSource.create(seed), 1 + seed % 4);
            List<Integer> presses = solution(lamps);
            check(!presses.isEmpty(), "solved from the start: " + seed);
            Puzzle.Answer last = Puzzle.Answer.NOTHING;
            for (int press : presses) last = lamps.click(lamps.place(press));
            check(last == Puzzle.Answer.SOLVED, "not solved: " + seed);
            lamps.clear();
        }
        Puzzle.Tones tones = new Puzzle.Tones(helper.getLevel(), floor, RandomSource.create(1), 1);
        for (int i = 0; i < 120; i++) tones.tick();
        int wrong = (tones.tune().get(0) + 1) % 4;
        check(tones.click(tones.place(wrong)) == Puzzle.Answer.WRONG, "a wrong note passes");
        for (int i = 0; i < 120; i++) tones.tick();
        Puzzle.Answer last = Puzzle.Answer.NOTHING;
        for (int note : tones.tune()) last = tones.click(tones.place(note));
        check(last == Puzzle.Answer.SOLVED, "tune not accepted: " + last);
        tones.clear();
        helper.succeed();
    }

    /** Falling costs lives, never items; the last fall ends it. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void fallingCostsALife(GameTestHelper helper) {
        ServerPlayer player = join(helper);
        player.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        ExpeditionRun run = Expeditions.start(List.of(player), BossKind.NIMBRIA, 1);
        int lives = run.lives();
        for (int i = 0; i <= lives; i++) {
            check(run.phase() != ExpeditionRun.Phase.END, "over too soon");
            player.invulnerableTime = 0;
            player.kill();
            check(player.isAlive() && player.getHealth() == player.getMaxHealth(), "dead");
        }
        check(run.phase() == ExpeditionRun.Phase.END, "goes on without lives");
        for (int i = 0; i < 400 && !run.isOver(); i++) run.tick();
        check(run.isOver() && player.level() == helper.getLevel(), "not sent home");
        check(player.getInventory().countItem(Items.DIAMOND) == 7 && Expeditions.best(player, BossKind.NIMBRIA, 1) < 0, "items lost or victory kept");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    /** The gate gathers a team, the key of the leader pays for all, votes are counted, and a player who leaves does not stop the others. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTeamGoesTogether(GameTestHelper helper) {
        BlockPos gate = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.getLevel().setBlockAndUpdate(gate, ModBlocks.EXPEDITION_GATE.get().defaultBlockState());
        ServerPlayer leader = join(helper, false), second = join(helper, false), third = join(helper, false), late = join(helper, false);
        for (ServerPlayer player : List.of(leader, second, third, late)) player.teleportTo(gate.getX() + 1.5, gate.getY(), gate.getZ() + 0.5);
        for (ServerPlayer player : List.of(leader, second, third)) ExpeditionLobbies.join(player, gate);
        ExpeditionLobbies.click(second, new LobbyClick(gate, Click.START, 0));
        check(Expeditions.of(second) == null, "a member starts without the leader");
        ExpeditionLobbies.click(leader, new LobbyClick(gate, Click.START, 0));
        check(Expeditions.of(leader) == null, "started without a key");
        ExpeditionLobbies.click(leader, new LobbyClick(gate, Click.DIFFICULTY, 4));
        ExpeditionLobbies.click(leader, new LobbyClick(gate, Click.CLOSED, 0));
        ExpeditionLobbies.join(late, gate);
        ExpeditionLobbies.click(leader, new LobbyClick(gate, Click.DUNGEON, BossKind.GUARDIANS.indexOf(BossKind.TALIKUS)));
        third.getInventory().add(new ItemStack(ModItems.TALIKUS_KEY.get()));
        ExpeditionLobbies.click(leader, new LobbyClick(gate, Click.START, 0));
        check(Expeditions.of(leader) == null, "started with the key of a member");
        leader.getInventory().add(new ItemStack(ModItems.TALIKUS_KEY.get()));
        ExpeditionLobbies.click(leader, new LobbyClick(gate, Click.START, 0));
        ExpeditionRun run = Expeditions.of(leader);
        check(run != null && run.has(second.getUUID()) && run.has(third.getUUID()) && !run.has(late.getUUID()), "wrong team");
        check(run.difficulty == 1 && run.total == 4 && run.dungeon == BossKind.TALIKUS && leader.getInventory().isEmpty() && !third.getInventory().isEmpty(), "difficulty " + run.difficulty + " or key kept");
        second.drop(new ItemStack(Items.EMERALD, 3), false, true);

        while (run.phase() != ExpeditionRun.Phase.CHOICE) {
            run.tick();
            if (run.phase() == ExpeditionRun.Phase.PLAY) for (Mob mob : level(leader).getEntitiesOfClass(Mob.class, run.room().inside())) if (run.isFoe(mob)) mob.setHealth(0);
        }
        // one to three rooms are drawn; the only one opens by itself
        boolean vote = run.choices().size() > 1;
        RoomKind wanted = run.choices().get(vote ? 1 : 0);
        for (int i = 0; i < 60; i++) run.tick();
        if (vote) {
            run.pick(leader, ExpeditionNetwork.OfferKind.ROOMS, 0);
            run.pick(second, ExpeditionNetwork.OfferKind.ROOMS, 1);
            run.tick();
            check(run.rooms().size() == 1, "does not wait for the third vote");
            run.pick(third, ExpeditionNetwork.OfferKind.ROOMS, 1);
            run.tick();
        }
        check(run.rooms().size() == 2 && run.rooms().get(1) == wanted, "the vote is not followed: " + run.rooms());

        third.server.getPlayerList().remove(third);
        check(!run.has(third.getUUID()) && !run.isOver(), "one leaves and all stop");
        while (run.phase() != ExpeditionRun.Phase.END) {
            leader.invulnerableTime = 0;
            leader.kill();
        }
        for (int i = 0; i < 400 && !run.isOver(); i++) run.tick();
        check(run.isOver() && leader.level() == helper.getLevel() && second.level() == helper.getLevel(), "not all at home");
        check(second.getInventory().countItem(Items.EMERALD) == 3, "the thrown emeralds are lost");
        for (ServerPlayer player : List.of(leader, second, late)) player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boostsChangeTheBlows(GameTestHelper helper) {
        ServerPlayer player = join(helper);
        ExpeditionRun run = Expeditions.start(List.of(player), BossKind.NIMBRIA, 1);
        float before = player.getMaxHealth();
        run.give(player, Boost.VITALITY);
        run.give(player, Boost.VITALITY);
        check(player.getMaxHealth() == before + 8, "health " + player.getMaxHealth());
        run.give(player, Boost.EXECUTION);
        run.give(player, Boost.STRENGTH);
        LivingEntity zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(player.serverLevel());
        zombie.moveTo(run.room().middle());
        zombie.hurt(player.damageSources().playerAttack(player), 5);
        check(zombie.getHealth() < 15.5F && zombie.getHealth() > 13, "strength: " + zombie.getHealth());
        zombie.setHealth(8);
        zombie.invulnerableTime = 0;
        zombie.hurt(player.damageSources().playerAttack(player), 5);
        check(zombie.isDeadOrDying(), "not executed: " + zombie.getHealth());
        Expeditions.sendHome(player);
        check(player.getMaxHealth() == before && run.isOver(), "the power stays at home");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theKeyComesFromThePocketsOrTheRing(GameTestHelper helper) {
        ServerPlayer player = join(helper);
        check(!ExpeditionLobbies.pay(player, ModItems.TITANE_KEY.get()), "paid with nothing");
        ItemStack ring = new ItemStack(ModItems.KEYRING.get());
        KeyringItem.add(ring, new ItemStack(ModItems.TITANE_KEY.get()));
        player.getInventory().add(ring);
        check(!ExpeditionLobbies.pay(player, ModItems.AMETHYST_KEY.get()), "wrong key accepted");
        check(ExpeditionLobbies.pay(player, ModItems.TITANE_KEY.get()), "the ring is not searched");
        check(!ExpeditionLobbies.pay(player, ModItems.TITANE_KEY.get()), "the key was not taken");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    /** Without protection one blow is enough; without a bag the chest stays shut, and it opens once. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gearAndBagMatter(GameTestHelper helper) {
        ServerPlayer player = join(helper, false);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // a player who just arrived cannot be hurt
        helper.runAfterDelay(80, () -> gearAndBag(helper, player));
    }

    private static void gearAndBag(GameTestHelper helper, ServerPlayer player) {
        ExpeditionRun run = Expeditions.start(List.of(player), BossKind.VITALYS, 1);
        while (run.phase() != ExpeditionRun.Phase.PLAY) run.tick();
        // the foes can be found once the chunks of the room are awake
        helper.runAfterDelay(20, () -> gearAndBag(helper, player, run));
    }

    private static void gearAndBag(GameTestHelper helper, ServerPlayer player, ExpeditionRun run) {
        Mob foe = level(player).getEntitiesOfClass(Mob.class, run.room().inside(), run::isFoe).get(0);
        int lives = run.lives();
        blow(player, foe);
        check(run.lives() == lives - 1, "a player without protection stands");
        player.getInventory().add(new ItemStack(ModItems.INVOKER_STONE.get()));
        blow(player, foe);
        check(run.lives() == lives - 1 && player.getHealth() < player.getMaxHealth(), "the stone does not protect");
        while (run.phase() != ExpeditionRun.Phase.CHOICE) {
            run.tick();
            for (Mob mob : level(player).getEntitiesOfClass(Mob.class, run.room().inside())) if (run.isFoe(mob)) mob.setHealth(0);
        }
        BlockPos chest = run.chestPlace();
        check(chest != null && level(player).getBlockState(chest).is(ModBlocks.AMETHYST_CHEST.get()), "no chest");
        run.click(player, chest);
        check(Expeditions.kept(player) == 0, "loot without a bag");
        player.getInventory().add(new ItemStack(ModItems.DUNGEON_LEATHER_BACKPACK.get()));
        run.click(player, chest);
        int prizes = Expeditions.kept(player);
        run.click(player, chest);
        check(prizes >= 1 && Expeditions.kept(player) == prizes, prizes + " prizes, then " + Expeditions.kept(player));
        Expeditions.sendHome(player);
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    private static void blow(ServerPlayer player, Mob foe) {
        player.removeAllEffects();
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().mobAttack(foe), 2);
    }

    /** The fighters of Manelios come back smaller, once; each foe of each dungeon can be made at each size. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void foesOfEachDungeon(GameTestHelper helper) {
        ServerPlayer player = join(helper);
        for (BossKind dungeon : BossKind.GUARDIANS) {
            for (int size = 1; size <= 4; size++) {
                for (DungeonFoe foe : DungeonFoe.values()) {
                    Mob mob = foe.type(dungeon).create(helper.getLevel());
                    foe.prepare(mob, dungeon, size - 1);
                    check(mob.getMaxHealth() > 0 && mob.hasCustomName(), foe + " of " + dungeon);
                }
            }
        }
        ExpeditionRun run = Expeditions.start(List.of(player), BossKind.MANELIOS, 1);
        while (run.phase() != ExpeditionRun.Phase.PLAY) run.tick();
        helper.runAfterDelay(20, () -> split(helper, player, run));
    }

    private static void split(GameTestHelper helper, ServerPlayer player, ExpeditionRun run) {
        for (int i = 0; i < 40; i++) {
            Mob fighter = level(player).getEntitiesOfClass(Mob.class, run.room().inside(), run::isFoe).stream().filter(mob -> mob instanceof net.minecraft.world.entity.monster.Drowned drowned && !drowned.isBaby() && mob.isAlive()).findFirst().orElse(null);
            if (fighter == null) {
                for (Mob mob : level(player).getEntitiesOfClass(Mob.class, run.room().inside())) if (run.isFoe(mob)) mob.discard();
                for (int j = 0; j < 30; j++) run.tick();
                if (run.phase() == ExpeditionRun.Phase.PLAY) continue;
                break;
            }
            int before = run.countMobs();
            fighter.hurt(player.damageSources().playerAttack(player), 10000);
            check(run.countMobs() == before + 1, "it did not split: " + before + ", " + run.countMobs());
            for (Mob small : level(player).getEntitiesOfClass(Mob.class, run.room().inside(), mob -> run.isFoe(mob) && mob.isBaby() && mob.isAlive())) small.hurt(player.damageSources().playerAttack(player), 10000);
            check(run.countMobs() == before - 1, "they split again");
            break;
        }
        Expeditions.sendHome(player);
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    /** A player the server really knows: the one of the test helper has no channel. */
    private static ServerPlayer join(GameTestHelper helper) {
        return join(helper, true);
    }

    private static ServerPlayer join(GameTestHelper helper, boolean creative) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "explorer")) {
            @Override
            public boolean isCreative() {
                return creative;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.server.getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
