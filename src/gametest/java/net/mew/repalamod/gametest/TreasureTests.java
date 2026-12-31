package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.content.treasure.Hearts;
import net.mew.repalamod.content.treasure.Seasons;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.time.LocalDate;
import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class TreasureTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void flaskGivesBackWhatItTook(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack flask = new ItemStack(ModItems.FLASK_BOTTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, flask);
        for (int points : new int[] {7, 345, 1000, 5000}) {
            player.giveExperienceLevels(-1000);
            player.giveExperiencePoints(points);
            check(FlaskItem.points(player) == points, points + " counted as " + FlaskItem.points(player));
            flask.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            int kept = Math.min(points, FlaskItem.CAPACITY);
            check(FlaskItem.stored(flask) == kept && FlaskItem.points(player) == points - kept, points + ": stored " + FlaskItem.stored(flask) + ", left " + FlaskItem.points(player));
            player.setShiftKeyDown(true);
            flask.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            check(FlaskItem.stored(flask) == 0 && Math.abs(FlaskItem.points(player) - points) <= 1, points + " came back as " + FlaskItem.points(player));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heartsStopAtFiveAndSurviveDeath(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (int i = 0; i < Hearts.MAX; i++) check(Hearts.eat(player, ItemStack.EMPTY), "heart refused at " + i);
        check(!Hearts.eat(player, ItemStack.EMPTY) && player.getMaxHealth() == 30.0F, "health " + player.getMaxHealth());
        FakePlayer reborn = player(helper);
        reborn.restoreFrom(player, false);
        Hearts.onRespawn(new PlayerEvent.PlayerRespawnEvent(reborn, false));
        check(Hearts.count(reborn) == Hearts.MAX && reborn.getMaxHealth() == 30.0F && reborn.getHealth() == 30.0F, "after death " + reborn.getHealth() + "/" + reborn.getMaxHealth());
        helper.succeed();
    }

    /** Crops need light, and the test server has no sky light. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void pollenGrowsASquare(GameTestHelper helper) {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) helper.setBlock(CENTER.offset(x, 3, z), Blocks.GLOWSTONE);
        helper.startSequence().thenWaitUntil(() -> check(helper.getLevel().getRawBrightness(helper.absolutePos(CENTER.offset(3, 1, 3)), 0) >= 8, "dark")).thenIdle(20).thenExecute(() -> grow(helper));
    }

    private static void grow(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 7, 1, 7)) {
            helper.setBlock(pos, Blocks.FARMLAND);
            helper.setBlock(pos.above(), Blocks.WHEAT);
        }
        use(helper, ModItems.TITANE_POLLEN.get(), CENTER);
        int grown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 7, 2, 7)) if (helper.getBlockState(pos).getValue(CropBlock.AGE) > 0) grown++;
        check(grown == 25, grown + " plants grown");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void magicalToolTurnsWhatItCan(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.FURNACE);
        use(helper, ModItems.MAGICAL_TOOL.get(), CENTER);
        check(helper.getBlockState(CENTER).getValue(FurnaceBlock.FACING) == Direction.EAST, "furnace " + helper.getBlockState(CENTER));
        helper.setBlock(CENTER, Blocks.OAK_DOOR);
        var door = helper.getBlockState(CENTER);
        use(helper, ModItems.MAGICAL_TOOL.get(), CENTER);
        check(helper.getBlockState(CENTER) == door, "half a door turned");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ticketsFollowTheCalendarAndGiveNothing(GameTestHelper helper) {
        check(Seasons.easter(2024).equals(LocalDate.of(2024, 3, 31)) && Seasons.easter(2025).equals(LocalDate.of(2025, 4, 20)) && Seasons.easter(2027).equals(LocalDate.of(2027, 3, 28)), "Easter 2027 " + Seasons.easter(2027));
        check(Seasons.ticketOf(LocalDate.of(2025, 4, 27)) == ModItems.EASTER_TICKET.get() && Seasons.ticketOf(LocalDate.of(2025, 4, 28)) == null
                && Seasons.ticketOf(LocalDate.of(2025, 7, 14)) == ModItems.JULY_TICKET.get() && Seasons.ticketOf(LocalDate.of(2025, 12, 25)) == null, "wrong ticket");
        check(Seasons.luckyBlockOf(LocalDate.of(2025, 4, 27)) == ModBlocks.EASTER_LUCKY_BLOCK.get() && Seasons.luckyBlockOf(LocalDate.of(2025, 10, 31)) == ModBlocks.HALLOWEEN_LUCKY_BLOCK.get()
                && Seasons.luckyBlockOf(LocalDate.of(2025, 2, 1)) == null, "wrong lucky block");
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.JULY_TICKET.get()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(player.getMainHandItem().is(ModItems.JULY_TICKET.get()) && player.getInventory().items.stream().filter(stack -> !stack.isEmpty()).count() == 1, "a ticket gave something");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batteryBurns(GameTestHelper helper) {
        check(ForgeHooks.getBurnTime(new ItemStack(ModItems.ENDIUM_BATTERY.get()), null) == 32000, "burn time");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, Item item, BlockPos at) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(at);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        if (!stack.onItemUseFirst(context).consumesAction()) stack.useOn(context);
    }

    /** A new one each time: the factory would hand the same player to every test. */
    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "treasure"));
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER)));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
