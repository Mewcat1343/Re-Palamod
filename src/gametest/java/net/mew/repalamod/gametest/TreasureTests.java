package net.mew.repalamod.gametest;

import net.mew.repalamod.content.alchemy.ExtractorBlock;
import net.mew.repalamod.content.alchemy.ExtractorEntity;
import net.mew.repalamod.content.alchemy.GlueBlock;
import net.mew.repalamod.content.alchemy.Glueball;
import net.mew.repalamod.content.alchemy.Sap;
import net.mew.repalamod.content.alchemy.TappedLogBlock;
import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.machine.TankBlockEntity;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.time.LocalDate;
import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class TreasureTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    /** Seven potions of one kind, or one bucket, never both. */
    @GameTest(template = "empty")
    public static void flaskKeepsOneThing(GameTestHelper helper) {
        ItemStack flask = new ItemStack(ModItems.FLASK_BOTTLE.get()), speed = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS), jump = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.LEAPING);
        for (int i = 0; i < FlaskItem.DOSES; i++) check(FlaskItem.pour(flask, speed), "dose " + i);
        check(!FlaskItem.pour(flask, speed) && FlaskItem.look(flask) == 6, "eighth dose");
        FakePlayer player = player(helper);
        for (int i = 0; i < FlaskItem.DOSES; i++) {
            check(!FlaskItem.pour(flask, jump) && FlaskItem.fill(flask, new FluidStack(Fluids.WATER, 100), false) == 0, "mixed at " + i);
            player.removeAllEffects();
            flask = flask.finishUsingItem(helper.getLevel(), player);
            check(player.hasEffect(MobEffects.MOVEMENT_SPEED), "no effect at " + i);
        }
        check(FlaskItem.doses(flask) == 0 && FlaskItem.fill(flask, new FluidStack(Fluids.LAVA, 5000), false) == FlaskItem.CAPACITY && !FlaskItem.pour(flask, jump), "lava");
        helper.succeed();
    }

    /** One flask of a stack is filled at the source, in creative mode too, and given back to the world. */
    @GameTest(template = "empty")
    public static void flasksWorkAsBuckets(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (var block : java.util.List.of(Blocks.WATER, Blocks.LAVA, ModBlocks.ANGELIC_WATER.get())) for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
            player.getInventory().clearContent();
            player.setGameMode(mode);
            helper.setBlock(CENTER.below(), Blocks.STONE);
            helper.setBlock(CENTER, block);
            player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.above(2))));
            player.setXRot(90);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLASK_BOTTLE.get(), 16));
            player.setItemInHand(InteractionHand.MAIN_HAND, player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject());
            check(player.getMainHandItem().getCount() == 15 && helper.getBlockState(CENTER).isAir(), mode + " left " + player.getMainHandItem() + " and " + helper.getBlockState(CENTER));
            ItemStack full = player.getInventory().items.stream().filter(stack -> FlaskItem.fluid(stack).getAmount() == FlaskItem.CAPACITY).findFirst().orElse(ItemStack.EMPTY);
            check(!full.isEmpty() && full.getCount() == 1, "no full flask of " + block);
            player.setItemInHand(InteractionHand.MAIN_HAND, full.copy());
            player.setItemInHand(InteractionHand.MAIN_HAND, player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject());
            check(helper.getBlockState(CENTER).is(block), "not poured: " + helper.getBlockState(CENTER));
            check(mode == GameType.CREATIVE || ItemStack.isSameItemSameTags(player.getMainHandItem(), new ItemStack(ModItems.FLASK_BOTTLE.get())), "not as new: " + player.getMainHandItem().getTag());
            helper.setBlock(CENTER, Blocks.AIR);
        }
        helper.succeed();
    }

    /** One log is worth six flasks, then it is dead; the seventh flask stays empty. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void sapLeavesTheLogForTheFlask(GameTestHelper helper) {
        FakePlayer player = player(helper);
        BlockPos log = CENTER, tap = CENTER.north();
        helper.setBlock(log, ModBlocks.MAPLE.log().get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        helper.setBlock(tap, ModBlocks.EXTRACTOR.get().defaultBlockState().setValue(ExtractorBlock.FACING, Direction.NORTH));
        ExtractorEntity entity = (ExtractorEntity) helper.getBlockEntity(tap);
        Runnable click = () -> helper.getBlockState(tap).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(helper.absoluteVec(tap.getCenter()), Direction.NORTH, helper.absolutePos(tap), false));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLASK_BOTTLE.get()));
        click.run();
        int[] full = {0};
        helper.onEachTick(() -> {
            if (full[0] >= 6 || FlaskItem.fluid(entity.flask()).getAmount() < FlaskItem.CAPACITY) return;
            check(FlaskItem.fluid(entity.flask()).getFluid() == Sap.MAPLE.fluid(), "another sap");
            full[0]++;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLASK_BOTTLE.get()));
            click.run();
        });
        helper.runAtTickTime(100, () -> check(helper.getBlockState(log).is(ModBlocks.TAPPED_LOG.get()) && helper.getBlockState(log).getValue(TappedLogBlock.WOOD) == Sap.MAPLE, "log " + helper.getBlockState(log)));
        helper.runAtTickTime(480, () -> {
            check(full[0] == 6 && entity.damage() == TappedLogBlock.UNITS, full[0] + " flasks, damage " + entity.damage() + ", hung " + entity.flask() + entity.flask().getTag() + " removed " + entity.isRemoved() + " log " + helper.getBlockState(log) + " tap " + helper.getBlockState(tap));
            check(helper.getBlockState(log) == ModBlocks.DEAD.log().get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), "end " + helper.getBlockState(log));
            check(FlaskItem.fluid(entity.flask()).isEmpty() && !helper.getBlockState(tap).getValue(ExtractorBlock.RUNNING), "dead wood gives sap");
            helper.succeed();
        });
    }

    /** Two saps in the tanks and a pattern in the hot cauldron make the ball of both; its puddle works once. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void saps(GameTestHelper helper) {
        for (Sap one : Sap.values()) for (Sap other : Sap.values()) if (one != other && one != Sap.WATER_BIRCH && other != Sap.WATER_BIRCH) check(Glueball.of(one, other) != null && Glueball.of(one, other) == Glueball.of(other, one), one + " and " + other);
        helper.setBlock(CENTER.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(CENTER, ModBlocks.CAULDRON_CORE.get());
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(CENTER.relative(side), ModBlocks.CAULDRON_CASING.get());
        Sap[] saps = {Sap.OSTRYA, Sap.JACARANDA};
        for (int i = 0; i < 2; i++) {
            BlockPos tank = CENTER.relative(i == 0 ? Direction.WEST : Direction.EAST).above();
            helper.setBlock(tank, ModBlocks.GOLDEN_TANK.get());
            ((TankBlockEntity) helper.getBlockEntity(tank)).tank().fill(new FluidStack(saps[i].fluid(), 1000), IFluidHandler.FluidAction.EXECUTE);
        }
        helper.spawnItem(ModItems.GLUEBALL_PATTERN.get(), CENTER.getX() + 0.5F, CENTER.getY() + 1.1F, CENTER.getZ() + 0.5F).setDeltaMovement(0, 0, 0);
        helper.spawnItem(ModItems.LIGHTNING_POTION.get(), CENTER.getX() + 0.5F, CENTER.getY() + 1.1F, CENTER.getZ() + 0.5F).setDeltaMovement(0, 0, 0);
        helper.spawnItem(ModBlocks.OSTRYA.log().get().asItem(), CENTER.getX() + 0.5F, CENTER.getY() + 1.1F, CENTER.getZ() + 0.5F).setDeltaMovement(0, 0, 0);
        helper.runAtTickTime(60, () -> {
            helper.assertItemEntityPresent(ModItems.CYAN_GLUEBALL.get(), CENTER, 6);
            helper.assertItemEntityPresent(ModBlocks.OSTRYA.shinyLog().get().asItem(), CENTER, 6);
            check(((TankBlockEntity) helper.getBlockEntity(CENTER.west().above())).tank().getFluidAmount() == 500, "tank not drained");
            BlockPos puddle = CENTER.offset(3, 0, 3);
            helper.setBlock(puddle.below(), Blocks.STONE);
            helper.setBlock(puddle, ModBlocks.GLUE.get().defaultBlockState().setValue(GlueBlock.BALL, Glueball.RED));
            FakePlayer player = player(helper);
            player.setHealth(10);
            helper.getBlockState(puddle).entityInside(helper.getLevel(), helper.absolutePos(puddle), player);
            check(player.getHealth() == 12 && helper.getBlockState(puddle).isAir(), "health " + player.getHealth());
            helper.succeed();
        });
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
