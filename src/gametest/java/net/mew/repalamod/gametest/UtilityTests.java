package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.content.block.ElevatorBlock;
import net.mew.repalamod.content.drawer.DrawerBlock;
import net.mew.repalamod.content.drawer.DrawerEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Drawers, elevators and fertile soil. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class UtilityTests {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    @GameTest(template = "empty")
    public static void drawersKeepManyStacks(GameTestHelper helper) {
        Block block = ModBlocks.DRAWERS.get(0).get();
        helper.setBlock(CENTER, block);
        BlockPos at = helper.absolutePos(CENTER);
        DrawerEntity drawer = (DrawerEntity) helper.getBlockEntity(CENTER);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 64));
        for (int i = 10; i < 20; i++) player.getInventory().setItem(i, new ItemStack(i == 15 ? Items.DIRT : Items.COBBLESTONE, 64));
        click(helper, player);
        check(drawer.count() == 64 && player.getMainHandItem().isEmpty(), "first click: " + drawer.count());
        click(helper, player);
        check(drawer.count() == 10 * 64, "second click: " + drawer.count());
        check(drawer.put(new ItemStack(Items.DIRT, 5), false).getCount() == 5, "two kinds");
        while (drawer.put(new ItemStack(Items.COBBLESTONE, 64), false).isEmpty()) ;
        check(drawer.count() == DrawerEntity.BASE * 64 && drawer.signal() == 15, "full at " + drawer.count());

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TITANE_DRAWER_UPGRADE.get(), 5));
        for (int i = 0; i < 5; i++) click(helper, player);
        check(player.getMainHandItem().getCount() == 1 && drawer.room() == (32 + 4 * 64) * 64, "upgrades: " + drawer.room());
        for (int i = 0; i < 190; i++) drawer.put(new ItemStack(Items.COBBLESTONE, 64), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        click(helper, player);
        check(drawer.upgrades().size() == 3, "one can be taken back");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // the upgrade just taken
        click(helper, player);
        check(drawer.upgrades().size() == 3, "it would overflow");
        player.setShiftKeyDown(false);

        int held = drawer.count();
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(), at, drawer);
        check(drops.size() == 1, "drops " + drops);
        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER, block);
        BlockItem.updateCustomBlockEntityTag(helper.getLevel(), player, at, drops.get(0));
        DrawerEntity again = (DrawerEntity) helper.getBlockEntity(CENTER);
        check(again.count() == held && again.upgrades().size() == 3 && again.kind().is(Items.COBBLESTONE), "lost: " + again.count());

        check(again.put(drops.get(0), false) == drops.get(0), "a drawer in a drawer");
        ItemStack out = again.take(1000, false);
        check(out.getCount() == 64 && again.count() == held - 64, "took " + out);
        check(!Block.getDrops(block.defaultBlockState(), helper.getLevel(), at, null).get(0).hasTag(), "an empty drawer does not stack");
        helper.succeed();
    }

    /** From a hopper into the drawer, then out of it. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void hoppersFillAndEmptyDrawers(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.HOPPER);
        helper.setBlock(CENTER.above(), ModBlocks.DRAWERS.get(12).get());
        helper.setBlock(CENTER.above(2), Blocks.HOPPER);
        ((HopperBlockEntity) helper.getBlockEntity(CENTER.above(2))).setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        helper.succeedWhen(() -> {
            HopperBlockEntity below = (HopperBlockEntity) helper.getBlockEntity(CENTER);
            check(below.countItem(Items.IRON_INGOT) == 5, "below: " + below.countItem(Items.IRON_INGOT));
            check(((DrawerEntity) helper.getBlockEntity(CENTER.above())).kind().isEmpty(), "still something");
        });
    }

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

    private static void click(GameTestHelper helper, Player player) {
        BlockPos at = helper.absolutePos(CENTER);
        Direction front = helper.getBlockState(CENTER).getValue(DrawerBlock.FACING);
        helper.getBlockState(CENTER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), front, at, false));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
