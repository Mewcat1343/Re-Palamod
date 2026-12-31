package net.mew.repalamod.content.travel;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class TravelTests {
    @GameTest(template = "empty", batch = "travel")
    public static void homesAndVisits(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 1, 8)) helper.setBlock(pos, Blocks.STONE);
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer one = join(helper, "one", 1), two = join(helper, "two", 6);
        try {
            Vec3 home = one.position();
            check(!TravelCommands.home(one, "home"), "a home that was never set");
            check(TravelCommands.setHome(one, "home") && TravelCommands.setHome(one, "b") && TravelCommands.setHome(one, "c") && !TravelCommands.setHome(one, "d"), "wrong number of homes");
            check(TravelCommands.forget(one, "c") && !TravelCommands.home(one, "c"), "c is still there");

            place(helper, one, 4, 4);
            check(TravelCommands.home(one, "home"), "home refused");
            pass(server, Travel.SECONDS * 20 - 2);
            check(one.position().distanceTo(home) > 2, "too early");
            pass(server, 2);
            check(one.position().distanceTo(home) < 0.1, "not at home: " + one.position());

            // moving stops the journey
            place(helper, one, 4, 4);
            TravelCommands.home(one, "home");
            place(helper, one, 5, 4);
            pass(server, Travel.SECONDS * 20 + 2);
            check(one.position().distanceTo(home) > 2, "went home while walking");

            // a home filled with stone is refused
            helper.getLevel().setBlockAndUpdate(BlockPos.containing(home), Blocks.STONE.defaultBlockState());
            TravelCommands.home(one, "home");
            pass(server, Travel.SECONDS * 20 + 2);
            check(one.position().distanceTo(home) > 2, "sent into a wall: " + one.position());
            helper.getLevel().setBlockAndUpdate(BlockPos.containing(home), Blocks.AIR.defaultBlockState());

            check(!TravelCommands.reply(two, null, true), "nobody asked");
            check(TravelCommands.request(one, two, false) && TravelCommands.reply(two, null, true), "not accepted");
            pass(server, Travel.SECONDS * 20 + 2);
            check(one.distanceTo(two) < 0.5, "one is not beside two");
            check(!TravelCommands.reply(two, null, true), "accepted twice");
            place(helper, one, 1, 1);
            check(TravelCommands.request(one, two, true) && TravelCommands.reply(two, one, true), "not accepted");
            pass(server, Travel.SECONDS * 20 + 2);
            check(one.distanceTo(two) < 0.5, "two did not come");
            check(!one.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "a soft landing on solid ground");

            // to somebody who flies
            two.teleportTo(two.getX(), two.getY() + 60, two.getZ());
            // other tests leave rocks up there
            for (BlockPos pos : BlockPos.betweenClosed(two.blockPosition().offset(-2, -7, -2), two.blockPosition().offset(2, 3, 2))) {
                helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
            }
            check(TravelCommands.request(one, two, false) && TravelCommands.reply(two, null, true), "not accepted");
            pass(server, Travel.SECONDS * 20 + 2);
            check(one.distanceTo(two) < 2 && one.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "dropped in the air at " + one.position());
        } finally {
            for (ServerPlayer player : new ServerPlayer[] {one, two}) server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "travel_fight")
    public static void aFightHoldsBoth(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 1, 8)) helper.setBlock(pos, Blocks.STONE);
        MinecraftServer server = helper.getLevel().getServer();
        server.setPvpAllowed(true);
        ServerPlayer one = join(helper, "fighter", 3), two = join(helper, "runner", 4);
        // no harm in the first three seconds of a player
        helper.runAfterDelay(70, () -> {
            try {
                TravelCommands.setHome(two, "home");
                two.hurt(two.damageSources().playerAttack(one), 2);
                check(Combat.fights(one) && Combat.fights(two), "no fight");
                one.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
                check(!net.mew.repalamod.content.economy.Economy.of(server).list(one, 5).ok() && !one.getMainHandItem().isEmpty(), "sword saved on the market");
                check(!TravelCommands.home(two, "home"), "fled by command");
                var portal = helper.getLevel();
                BlockPos near = helper.absolutePos(new BlockPos(4, 20, 1)), far = helper.absolutePos(new BlockPos(4, 20, 7));
                var metal = net.mew.repalamod.content.portal.PortalMetal.AMETHYST;
                for (BlockPos base : new BlockPos[] {near, far}) {
                    var frame = new net.mew.repalamod.content.portal.PortalFrame(base, net.minecraft.core.Direction.Axis.X, metal);
                    frame.build(portal);
                    frame.light(portal);
                }
                net.mew.repalamod.content.portal.PortalLinks.of(portal).link(net.minecraft.core.GlobalPos.of(portal.dimension(), near), net.minecraft.core.GlobalPos.of(portal.dimension(), far));
                for (boolean fighting : new boolean[] {true, false}) {
                    ServerPlayer walker = fighting ? two : join(helper, "walker", 2);
                    walker.setPortalCooldown(0);
                    Vec3 before = walker.position();
                    portal.getBlockState(near).entityInside(portal, near, walker);
                    check(walker.position().distanceTo(before) < 0.1 == fighting, (fighting ? "fled by" : "stopped at") + " the portal");
                    if (!fighting) server.getPlayerList().remove(walker);
                }
                for (BlockPos pos : BlockPos.betweenClosed(near.offset(-4, -2, -2), far.offset(4, 6, 2))) portal.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
                for (int i = 0; i < Combat.SECONDS; i++) Combat.second(server);
                check(!Combat.fights(two) && TravelCommands.home(two, "home"), "held for too long");

                two.invulnerableTime = 0;
                two.hurt(two.damageSources().playerAttack(one), 2);
                two.getInventory().add(new ItemStack(Items.DIAMOND, 7));
                server.getPlayerList().remove(two);
                check(two.isDeadOrDying(), "fled by leaving");
                check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(one.blockPosition()).inflate(8), item -> item.getItem().is(Items.DIAMOND)).size() == 1, "nothing dropped");
            } finally {
                for (ServerPlayer player : new ServerPlayer[] {one, two}) if (server.getPlayerList().getPlayer(player.getUUID()) != null) server.getPlayerList().remove(player);
            }
            helper.succeed();
        });
    }

    private static void pass(MinecraftServer server, int ticks) {
        for (int i = 0; i < ticks; i++) Travel.tick(server);
    }

    private static void place(GameTestHelper helper, ServerPlayer player, int x, int z) {
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 2, z)));
        player.teleportTo(helper.getLevel(), at.x, at.y, at.z, 0, 0);
    }

    private static ServerPlayer join(GameTestHelper helper, String name, int x) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), name)) {
            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.server.getPlayerList().placeNewPlayer(connection, player);
        player.setGameMode(GameType.SURVIVAL);
        place(helper, player, x, 1);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
