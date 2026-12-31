package net.mew.repalamod.content.mining;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class MiningTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void theGateLeadsThereAndBack(GameTestHelper helper) {
        ServerLevel home = helper.getLevel(), mine = home.getServer().getLevel(MiningWorld.KEY);
        check(mine != null, "no mining world");
        check(mine.getSeed() != home.getServer().overworld().getSeed(), "same land as the overworld");
        check(mine.getChunkSource().getGeneratorState().possibleStructureSets().isEmpty(), "structures over there");
        BlockPos gate = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos station = MiningWorld.GATE.station(mine, gate);
        check(mine.getBlockState(station).is(ModBlocks.MINING_GATE.get()) && station.getX() == gate.getX() && station.getZ() == gate.getZ(), "no gate at " + station);
        check(MiningWorld.GATE.station(mine, gate).equals(station), "a second gate");

        ServerPlayer player = join(helper);
        try {
            Vec3 start = Vec3.atBottomCenterOf(gate.offset(1, 0, 0));
            player.teleportTo(home, start.x, start.y, start.z, 0, 0);
            MiningWorld.GATE.travel(player, gate);
            check(player.level() == mine && player.distanceToSqr(station.getCenter()) < 9, "arrived at " + player.position());
            check(mine.noCollision(player) && !mine.isEmptyBlock(player.blockPosition().below()), "arrived in a wall or in the air");
            check(ModBlocks.MINING_GATE.get().defaultBlockState().getDestroyProgress(player, mine, station) == 0, "the gate over there can be taken");
            Factions.of(player.server).create(player, "Miners");
            check(Factions.of(player.server).claim(player, new Claim(MiningWorld.KEY, 0, 0)).message().getString().equals(net.minecraft.network.chat.Component.translatable("faction.repalamod.mining").getString()), "land claimed");
            MiningWorld.GATE.travel(player, station);
            check(player.level() == home && player.blockPosition().equals(BlockPos.containing(start)), "back at " + player.position());
        } finally {
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static ServerPlayer join(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "miner")) {
            @Override
            public boolean isCreative() {
                return false;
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
