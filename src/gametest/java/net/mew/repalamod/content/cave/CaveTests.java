package net.mew.repalamod.content.cave;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class CaveTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    private static FakePlayer player(GameTestHelper helper, String name) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absolutePos(CENTER).getCenter());
        return player;
    }

    @GameTest(template = "empty")
    public static void cavernsAreRareClosedAndAlwaysTheSame(GameTestHelper helper) {
        int found = 0, cells = 40 * 40;
        Map<Stratum, Integer> kinds = new EnumMap<>(Stratum.class);
        for (int i = 0; i < 40; i++) for (int j = 0; j < 40; j++) {
            Cavern cavern = Cavern.around(12345, i * 576 + 5, j * 576 + 5), again = Cavern.around(12345, i * 576 + 570, j * 576 + 300);
            check((cavern == null) == (again == null) && (cavern == null || cavern.x == again.x && cavern.stratum == again.stratum), "not the same twice");
            if (cavern == null) continue;
            found++;
            kinds.merge(cavern.stratum, 1, Integer::sum);
            check(Math.floorDiv(cavern.x - 104, 576) == i && Math.floorDiv(cavern.x + 104, 576) == i, "leaves its square");
            if (found > 40) continue;
            check(cavern.rooms().size() == 2 && cavern.column(cavern.x, cavern.z).way() == 0, "rooms " + cavern.rooms());
            for (Cavern.Room room : cavern.rooms()) check(room.edge() > room.near() && room.near() > 20, "room " + room);
            for (int x = -100; x <= 100; x += 3) for (int z = -100; z <= 100; z += 3) {
                Cavern.Column column = cavern.column(cavern.x + x, cavern.z + z);
                if (column.way() > 0.995D) check(column.ceiling() - column.floor() < 8, "open edge " + column);
                if (column.open()) check(column.floor() > cavern.bottom() && column.ceiling() < cavern.top(), "out of its height " + column + cavern.stratum);
            }
        }
        check(found > cells * 0.4 && found < cells * 0.5, found + " caverns");
        for (Stratum stratum : Stratum.values()) check(kinds.getOrDefault(stratum, 0) > found / 12, "few " + stratum + ": " + kinds);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void badAirNeedsAMaskAndFilters(GameTestHelper helper) {
        FakePlayer miner = player(helper, "miner");
        check(CaveHazards.equipped(miner, Stratum.PLAINS), "plains need gear");
        miner.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GAS_MASK.get()));
        check(!CaveHazards.breathe(miner, Stratum.TOXIC), "breathes without a filter");
        miner.getInventory().add(new ItemStack(ModItems.FILTER.get(), 2));
        for (int i = 0; i < 301; i++) check(CaveHazards.breathe(miner, Stratum.TOXIC), "out of air after " + i);
        check(miner.getInventory().countItem(ModItems.FILTER.get()) == 0 && CaveArmorItem.charge(miner.getItemBySlot(EquipmentSlot.HEAD)) == 299, "filters");
        check(!CaveHazards.breathe(miner, Stratum.VOLCANIC), "a mask against the heat");
        for (int i = 0; i < 6; i++) CaveHazards.second(miner, Stratum.VOLCANIC);
        check(!miner.isOnFire(), "hurt at once");
        CaveHazards.second(miner, Stratum.VOLCANIC);
        // one who has just come cannot be wounded, but burns
        check(miner.getRemainingFireTicks() > 0, "the heat does nothing");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void geodesAndChestsGiveTheirPrizes(GameTestHelper helper) {
        var level = helper.getLevel();
        FakePlayer miner = player(helper, "opener");
        BlockPos at = helper.absolutePos(CENTER), chest = at.east(2);
        level.setBlockAndUpdate(at, ModBlocks.GEODE_CRACKER.get().defaultBlockState());
        level.setBlockAndUpdate(chest, CaveChestBlock.full(Stratum.TOXIC, Direction.NORTH));
        miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EPIC_GEODE.get(), 2));
        for (int i = 0; i < 2; i++) level.getBlockState(at).use(level, miner, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.UP, at, false));
        check(miner.getMainHandItem().getCount() == 1, "two geodes at once");
        for (int i = 0; i < 2; i++) level.getBlockState(chest).use(level, miner, InteractionHand.MAIN_HAND, new BlockHitResult(chest.getCenter(), Direction.UP, chest, false));
        helper.runAfterDelay(90, () -> {
            var items = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(5)).stream().map(ItemEntity::getItem).toList();
            check(items.stream().filter(item -> item.is(ModItems.OPENED_EPIC_GEODE.get())).count() == 1, "not opened: " + items);
            check(items.size() >= 4, "the chest gave " + items);
            check(level.getBlockState(chest).getValue(CaveChestBlock.OPEN), "still shut");
            miner.getInventory().clearContent();
            miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.OPENED_EPIC_GEODE.get()));
            miner.getMainHandItem().use(level, miner, InteractionHand.MAIN_HAND);
            check(miner.getInventory().countItem(ModItems.OPENED_EPIC_GEODE.get()) == 0 && !miner.getInventory().isEmpty(), "an empty geode");
            helper.killAllEntities();
            helper.succeed();
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
