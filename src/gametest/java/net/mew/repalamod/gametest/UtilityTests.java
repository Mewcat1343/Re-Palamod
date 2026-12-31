package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.content.block.ElevatorBlock;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Elevators and fertile soil. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class UtilityTests {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    @GameTest(template = "empty")
    public static void elevatorsLeadUpAndDown(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "rider"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.server.getPlayerList().placeNewPlayer(connection, player);
        try {
            BlockPos low = helper.absolutePos(CENTER), high = low.above(20);
            helper.getLevel().setBlockAndUpdate(low, ModBlocks.ELEVATOR.get().defaultBlockState());
            helper.getLevel().setBlockAndUpdate(high, ModBlocks.ELEVATOR.get().defaultBlockState());
            player.teleportTo(helper.getLevel(), low.getX() + 0.5, low.getY() + 1, low.getZ() + 0.5, 0, 0);
            check(!ElevatorBlock.ride(player, -1), "went down from the lowest");
            player.jumpFromGround();
            check(player.getY() == high.getY() + 1, "up to " + player.getY());
            check(ElevatorBlock.ride(player, -1) && player.getY() == low.getY() + 1, "down to " + player.getY());
            helper.getLevel().setBlockAndUpdate(high.above(2), Blocks.STONE.defaultBlockState());
            check(!ElevatorBlock.ride(player, 1), "into a wall");
            helper.getLevel().setBlockAndUpdate(high.above(2), Blocks.AIR.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(high, Blocks.AIR.defaultBlockState());
        } finally {
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void cropsLikeFertileSoil(GameTestHelper helper) {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) helper.setBlock(CENTER.offset(x, 3, z), Blocks.GLOWSTONE);
        helper.startSequence().thenWaitUntil(() -> check(helper.getLevel().getRawBrightness(helper.absolutePos(CENTER.above()), 0) >= 9, "dark")).thenIdle(20).thenExecute(() -> {
            helper.setBlock(CENTER, ModBlocks.FERTILE_SOIL.get());
            helper.setBlock(CENTER.above(), Blocks.WHEAT);
            BlockPos at = helper.absolutePos(CENTER);
            check(Blocks.WHEAT.defaultBlockState().canSurvive(helper.getLevel(), at.above()), "wheat does not hold");
            for (int i = 0; i < 200; i++) helper.getBlockState(CENTER).randomTick(helper.getLevel(), at, helper.getLevel().random);
            helper.assertBlockPresent(Blocks.WHEAT, CENTER.above());
            check(helper.getBlockState(CENTER.above()).getValue(CropBlock.AGE) == 7, "age " + helper.getBlockState(CENTER.above()).getValue(CropBlock.AGE));
        }).thenSucceed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
