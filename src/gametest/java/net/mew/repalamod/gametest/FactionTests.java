package net.mew.repalamod.gametest;

import net.mew.repalamod.content.contract.Contract;
import java.util.List;
import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Faction.Rank;
import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.content.faction.FactionQuests;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.faction.Village;
import net.mew.repalamod.content.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Names are drawn for each test: the factions of the test world are kept from one run to the next. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class FactionTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void membersJoinByInvitationAndFollowRanks(GameTestHelper helper) {
        Factions factions = Factions.of(helper.getLevel().getServer());
        ServerPlayer leader = player(helper), guest = player(helper), other = player(helper);
        String name = name();
        check(!factions.create(leader, "a b").ok() && !factions.create(leader, "ab").ok(), "bad names accepted");
        check(factions.create(leader, name).ok() && !factions.create(guest, name.toUpperCase()).ok(), "same name twice");
        check(!factions.join(guest, name).ok(), "joined without invitation");
        check(factions.invite(leader, guest).ok() && factions.join(guest, name).ok(), "invitation refused");
        check(!factions.invite(guest, other).ok(), "a member invites");
        check(!factions.kick(guest, leader.getGameProfile().getName()).ok(), "a member excludes the leader");
        check(!factions.leave(leader).ok(), "the leader left the others");
        check(leader.isAlliedTo(guest) && !leader.isAlliedTo(other), "teams do not follow the faction");
        check(factions.rank(leader, guest.getGameProfile().getName(), Rank.LEADER).ok(), "no new leader");
        Faction faction = factions.of(guest);
        check(faction.members().get(guest.getUUID()) == Rank.LEADER && faction.members().get(leader.getUUID()) == Rank.OFFICER, "ranks " + faction.members());
        check(factions.leave(leader).ok() && !leader.isAlliedTo(guest), "still in the team");
        check(factions.disband(guest).ok() && factions.byName(name) == null, "not disbanded");
        done(helper);
    }

    /** Somebody knocks, the whole faction works for its quests, and its bank builds the village. */
    @GameTest(template = "empty")
    public static void factionsTakeRequestsQuestsAndBuild(GameTestHelper helper) {
        Factions factions = Factions.of(helper.getLevel().getServer());
        ServerPlayer leader = player(helper), member = player(helper);
        String name = name();
        factions.create(leader, name);
        check(factions.apply(member, name).ok() && factions.of(member) == null && !factions.apply(member, name).ok(), "the request");
        check(factions.invite(leader, member).ok() && factions.of(member) == factions.of(leader), "the request is not accepted");
        Faction faction = factions.of(leader);
        check(faction.leader().equals(leader.getUUID()), "the leader");

        long now = Quests.now(), before = faction.bank();
        int experience = faction.experience();
        List<Contract> kinds = List.copyOf(faction.quests.of(faction, now));
        for (int i = 0; i < FactionQuests.COUNT; i++) faction.quests.done[i] = FactionQuests.goal(kinds.get(i), i) - 1;
        for (Contract kind : kinds) for (Object each : candidates(kind)) FactionQuests.count(member, each, now);
        for (int i = 0; i < FactionQuests.COUNT; i++) check(faction.quests.done[i] == FactionQuests.goal(kinds.get(i), i), "quest " + kinds.get(i) + ": " + faction.quests.done[i]);
        check(faction.bank() == before + 7000 && faction.experience() == experience + 280, "paid " + faction.bank() + ", " + faction.experience());
        check(faction.quests.of(faction, now + 8L * 24 * 60 * 60 * 1000).size() == FactionQuests.COUNT && faction.quests.done[0] == 0, "the next week");

        double power = factions.power(faction);
        check(!factions.build(member, Village.WATCHTOWER).ok(), "built by a member");
        check(factions.build(leader, Village.WATCHTOWER).ok() && factions.power(faction) == power + 5 && faction.bank() == before + 5000, "the watchtower");
        check(!factions.build(leader, Village.WATCHTOWER).ok(), "the second level asks for the level 3 of the faction");
        check(factions.build(leader, Village.HOUSES).ok() && faction.most() == Factions.MAX_MEMBERS + 2, "the houses");
        Faction loaded = Factions.load(leader.server, factions.save(new net.minecraft.nbt.CompoundTag())).byName(name);
        check(loaded.village(Village.HOUSES) == 1 && loaded.movements.size() == 2 && loaded.movements.getFirst().amount() == -2000, "saved: " + loaded.movements);
        done(helper);
    }

    private static List<Object> candidates(Contract kind) {
        List<Object> all = new java.util.ArrayList<>(List.of(kind));
        net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValues().stream().map(net.minecraft.world.level.block.Block::defaultBlockState).filter(kind::counts).limit(1).forEach(all::add);
        net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues().stream().filter(kind::counts).limit(1).forEach(all::add);
        if (all.size() > 1) all.remove(0);
        return all;
    }

    /** The level brings power and rows; the chest and the bank are shared, saved, and never lost with the faction. */
    @GameTest(template = "empty")
    public static void factionsGrowAndShare(GameTestHelper helper) {
        Factions factions = Factions.of(helper.getLevel().getServer());
        ServerPlayer leader = player(helper), member = player(helper);
        String name = name();
        factions.create(leader, name);
        factions.invite(leader, member);
        factions.join(member, name);
        Faction faction = factions.of(leader);
        double power = factions.power(faction);
        for (int i = 0; i < 4; i++) Factions.earn(member, 50);
        check(faction.level() == 2 && factions.power(faction) == power + 5, "level " + faction.level() + ", power " + factions.power(faction));
        for (int i = 0; i < 1000; i++) Factions.earn(leader, 50);
        check(faction.level() == Faction.TOP_LEVEL && faction.experience() == Faction.needed(Faction.TOP_LEVEL), "level " + faction.level() + " with " + faction.experience());

        check(factions.openChest(leader).ok() && leader.containerMenu.slots.size() == 54 + 36, "slots: " + leader.containerMenu.slots.size());
        leader.containerMenu.getSlot(53).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
        factions.openChest(member);
        check(member.containerMenu.getSlot(53).getItem().getCount() == 7, "the other member sees nothing");
        check(!factions.disband(leader).ok(), "disbanded with a full chest");

        net.mew.repalamod.content.economy.Economy economy = net.mew.repalamod.content.economy.Economy.of(leader.server);
        long money = economy.money(leader), theirs = economy.money(member);
        check(factions.bank(member, 100).ok() && faction.bank() == 100 && economy.money(member) == theirs - 100, "deposit");
        check(!factions.bank(member, -50).ok() && !factions.bank(leader, -101).ok() && !factions.bank(member, theirs).ok(), "withdrawn by a member, or too much");
        check(factions.bank(leader, -40).ok() && economy.money(leader) == money + 40, "withdrawal");

        Faction loaded = Factions.load(leader.server, factions.save(new net.minecraft.nbt.CompoundTag())).byName(name);
        check(loaded.level() == Faction.TOP_LEVEL && loaded.bank() == 60, "saved: level " + loaded.level() + ", bank " + loaded.bank());

        net.minecraft.world.inventory.AbstractContainerMenu open = member.containerMenu;
        factions.kick(leader, member.getGameProfile().getName());
        check(!open.stillValid(member) && leader.containerMenu.stillValid(leader), "a former member keeps the chest open");
        leader.containerMenu.getSlot(53).set(net.minecraft.world.item.ItemStack.EMPTY);
        check(factions.disband(leader).ok() && economy.money(leader) == money + 100, "the bank is lost");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void landIsProtectedFromOthers(GameTestHelper helper) {
        Factions factions = Factions.of(helper.getLevel().getServer());
        ServerPlayer owner = player(helper), stranger = player(helper), ally = player(helper);
        String allies = name();
        factions.create(owner, name());
        factions.create(ally, allies);
        Claim here = Claim.of(helper.getLevel(), helper.absolutePos(CENTER));
        check(factions.claim(owner, here).ok(), "claim refused");
        try {
            helper.setBlock(CENTER, Blocks.STONE);
            stranger.gameMode.destroyBlock(helper.absolutePos(CENTER));
            helper.assertBlockPresent(Blocks.STONE, CENTER);
            stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 4));
            use(helper, stranger);
            helper.assertBlockPresent(Blocks.AIR, CENTER.above());
            check(FactionEvents.refuses(ally, helper.getLevel(), helper.absolutePos(CENTER), false), "a future ally opens chests");
            check(factions.ally(owner, allies).ok() && FactionEvents.refuses(ally, helper.getLevel(), helper.absolutePos(CENTER), false), "one side is enough");
            check(factions.ally(ally, factions.of(owner).name).ok() && !FactionEvents.refuses(ally, helper.getLevel(), helper.absolutePos(CENTER), false), "the ally cannot open");
            check(FactionEvents.refuses(ally, helper.getLevel(), helper.absolutePos(CENTER), true), "the ally builds");
            check(!ally.hurt(ally.damageSources().playerAttack(owner), 5), "allies hurt each other");
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 4));
            use(helper, owner);
            helper.assertBlockPresent(Blocks.DIRT, CENTER.above());
            owner.gameMode.destroyBlock(helper.absolutePos(CENTER));
            helper.assertBlockPresent(Blocks.AIR, CENTER);
        } finally {
            factions.disband(owner);
            factions.disband(ally);
        }
        done(helper);
    }

    /** Far from the tests: nothing else is claimed there. */
    @GameTest(template = "empty")
    public static void landNeedsPowerAndCanBeTaken(GameTestHelper helper) {
        Factions factions = Factions.of(helper.getLevel().getServer());
        ServerPlayer owner = player(helper), raider = player(helper);
        factions.create(owner, name());
        factions.create(raider, name());
        Claim first = new Claim(helper.getLevel().dimension(), 100_000 + owner.getRandom().nextInt(100_000), 5);
        for (int x = 0; x < 10; x++) check(factions.claim(owner, first.offset(x, 0)).ok(), "chunk " + x + " refused");
        check(!factions.claim(owner, first.offset(10, 0)).ok(), "more land than power");
        check(!factions.claim(raider, first).ok(), "took protected land");
        factions.changePower(owner.getUUID(), -2);
        check(factions.power(owner.getUUID()) == 8, "power " + factions.power(owner.getUUID()));
        check(factions.claim(raider, first).ok() && factions.at(first) == factions.of(raider), "weak land not taken");
        check(!factions.claim(raider, first.offset(5, 7)).ok(), "claimed far from home");
        check(factions.claim(raider, first.offset(1, 0)).ok() && !factions.claim(raider, first.offset(2, 0)).ok(), "takes more than the excess");

        Factions copy = Factions.load(helper.getLevel().getServer(), factions.save(new CompoundTag()));
        check(copy.at(first) != null && copy.at(first).name.equals(factions.of(raider).name) && copy.power(owner.getUUID()) == 8, "not saved");
        check(copy.of(owner).claims().size() == 8 && copy.of(owner).members().get(owner.getUUID()) == Rank.LEADER, "faction not saved");
        factions.disband(owner);
        factions.disband(raider);
        check(factions.at(first) == null, "land outlives its faction");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void commandsAreRegistered(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        String name = name();
        var commands = helper.getLevel().getServer().getCommands();
        for (String line : new String[] {"f", "f create " + name, "f map", "f info", "f info " + name, "f top", "f sethome", "f home", "f chat", "f chat"}) {
            commands.performPrefixedCommand(player.createCommandSourceStack(), line);
        }
        Factions factions = Factions.of(helper.getLevel().getServer());
        check(factions.of(player) != null && factions.of(player).name.equals(name), "/f create did nothing");
        commands.performPrefixedCommand(player.createCommandSourceStack(), "f disband");
        check(factions.of(player) == null, "/f disband did nothing");
        done(helper);
    }

    private static void use(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(CENTER);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), net.minecraft.core.Direction.UP, pos, false));
    }

    private static String name() {
        return "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name()));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER.north(2))));
        return player;
    }

    private static void done(GameTestHelper helper) {
        helper.killAllEntities();
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
