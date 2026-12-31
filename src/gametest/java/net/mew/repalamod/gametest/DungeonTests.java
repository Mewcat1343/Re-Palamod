package net.mew.repalamod.gametest;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.dungeon.DungeonEntranceFeature;
import net.mew.repalamod.content.expedition.ExpeditionGateBlock;
import net.mew.repalamod.content.dungeon.TideTowerFeature;
import net.mew.repalamod.content.dungeon.VaultBlock;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.worldgen.StructureFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class DungeonTests {
    private static final BlockPos CENTER = new BlockPos(4, 3, 4);

    @GameTest(template = "empty")
    public static void vaultOpensOnceAndOnlyWithAKey(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        for (RegistryObject<Item> key : List.of(ModItems.AMETHYST_KEY, ModItems.TITANE_KEY, ModItems.PALADIUM_KEY, ModItems.ENDIUM_KEY)) {
            helper.setBlock(CENTER, ModBlocks.VAULT.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_INGOT.get()));
            use(helper, player);
            check(!helper.getBlockState(CENTER).getValue(VaultBlock.OPEN), "opened without a key");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(key.get(), 2));
            use(helper, player);
            check(helper.getBlockState(CENTER).getValue(VaultBlock.OPEN) && items(helper) > 0, key.getId() + " gives nothing");
            helper.killAllEntities();
            use(helper, player);
            check(items(helper) == 0 && player.getMainHandItem().getCount() == 1, "opened twice");
        }
        helper.succeed();
    }

    /** Far above the test area, in a block of stone, since a vault only appears underground. */
    @GameTest(template = "empty")
    @SuppressWarnings("unchecked")
    public static void forgottenVaultIsBuiltInStoneOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos test = helper.absolutePos(CENTER);
        BlockPos center = new BlockPos((test.getX() & ~15) + 8, 200, (test.getZ() & ~15) + 8);
        Feature<NoneFeatureConfiguration> feature = (Feature<NoneFeatureConfiguration>) StructureFeature.FORGOTTEN_VAULT.get();
        RandomSource random = RandomSource.create(7);
        check(!feature.place(NoneFeatureConfiguration.INSTANCE, level, level.getChunkSource().getGenerator(), random, center), "built in the air");
        fill(level, center, Blocks.STONE.defaultBlockState());
        check(feature.place(NoneFeatureConfiguration.INSTANCE, level, level.getChunkSource().getGenerator(), random, center), "not built in stone");
        check(level.getBlockState(center.above()).is(ModBlocks.VAULT.get()), "no vault");
        for (Direction side : Direction.Plane.HORIZONTAL) {
            check(level.getBlockState(center.relative(side, 11)).is(Blocks.SPAWNER), "no spawner to the " + side);
            check(level.getBlockState(center.relative(side, 14)).is(Blocks.CHEST), "no chest to the " + side);
            for (int step = 1; step < 11; step++) check(level.isEmptyBlock(center.relative(side, step)), "way blocked to the " + side + " at " + step);
        }
        fill(level, center, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tideTowerIsDryAndCanBeClimbed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos test = helper.absolutePos(CENTER);
        BlockPos base = new BlockPos((test.getX() & ~15) + 8, 230, (test.getZ() & ~15) + 8);
        int floors = 3, roof = floors * TideTowerFeature.FLOOR_HEIGHT;
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-9, -4, -9), base.offset(9, 13, 9))) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        TideTowerFeature.build(level, RandomSource.create(3), base, floors, base.getY() + 13);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-6, 1, -6), base.offset(6, roof, 6))) {
            int x = pos.getX() - base.getX(), z = pos.getZ() - base.getZ();
            if (x * x + z * z <= 36) check(level.getFluidState(pos).isEmpty(), "water inside at " + pos.subtract(base));
        }
        check(level.getBlockState(base.above()).is(ModBlocks.VAULT.get()), "no vault");
        for (int floor = 0; floor < floors; floor++) {
            BlockPos ladder = base.above(floor * TideTowerFeature.FLOOR_HEIGHT + 1).relative(TideTowerFeature.ladderSide(floor), TideTowerFeature.RADIUS);
            for (int y = 0; y < TideTowerFeature.FLOOR_HEIGHT; y++) {
                BlockState state = level.getBlockState(ladder.above(y));
                check(state.is(Blocks.LADDER) && state.canSurvive(level, ladder.above(y)), "ladder broken on floor " + floor);
            }
            if (floor > 0) check(level.getBlockState(base.above(floor * TideTowerFeature.FLOOR_HEIGHT + 1)).is(Blocks.SPAWNER), "no guard on floor " + floor);
        }
        for (int y = 10; y <= roof; y++) {
            BlockPos ladder = base.offset(-TideTowerFeature.RADIUS - 2, y, 0);
            check(level.getBlockState(ladder).is(Blocks.LADDER) && level.getBlockState(ladder).canSurvive(level, ladder), "no way up from the sea at " + y);
        }
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-9, -4, -9), base.offset(9, roof + 4, 9))) {
            if (level.getBlockState(pos).hasBlockEntity()) level.removeBlockEntity(pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    /** Each entrance has its gate, that nobody breaks, its chests, and keeps its lava and water in place. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void entrancesLeadToTheirDungeon(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos test = helper.absolutePos(CENTER), floor = new BlockPos((test.getX() & ~15) + 8, 260, (test.getZ() & ~15) + 8);
        for (BossKind kind : BossKind.GUARDIANS) {
            for (int size = 1; size <= 4; size++) {
                String name = kind + " " + size;
                int radius = DungeonEntranceFeature.radius(size), chests = 0;
                DungeonEntranceFeature.build(level, RandomSource.create(5), floor, kind, size);
                BlockPos gate = floor.above(size);
                BlockState state = level.getBlockState(gate);
                check(state.getBlock() == ModBlocks.EXPEDITION_GATE.get() && state.getValue(ExpeditionGateBlock.SIZE) == size && state.getValue(ExpeditionGateBlock.DUNGEON) == BossKind.GUARDIANS.indexOf(kind) + 1, name + ": no gate");
                check(state.getDestroyProgress(helper.makeMockSurvivalPlayer(), level, gate) == 0, name + ": the gate breaks");
                check(level.isEmptyBlock(gate.south()) && level.isEmptyBlock(gate.south().above()), name + ": nobody can reach the gate");
                for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-radius, 0, -radius), floor.offset(radius, 1, radius))) {
                    if (level.getBlockState(pos).is(Blocks.CHEST)) chests++;
                    if (level.getFluidState(pos).isEmpty()) continue;
                    check(!level.getBlockState(pos.below()).isAir(), name + ": leaks below");
                    for (Direction side : Direction.Plane.HORIZONTAL) check(!level.getBlockState(pos.relative(side)).isAir(), name + ": leaks to the " + side);
                }
                check(chests == (size < 3 ? 2 : 4) && level.getServer().getLootData().getLootTable(DungeonEntranceFeature.chest(kind)) != LootTable.EMPTY, name + ": " + chests + " chests");
                for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-radius - 1, -9, -radius - 1), floor.offset(radius + 1, 18, radius + 1))) {
                    if (level.isEmptyBlock(pos)) continue;
                    if (level.getBlockState(pos).hasBlockEntity()) level.removeBlockEntity(pos);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        helper.succeed();
    }

    private static void fill(ServerLevel level, BlockPos center, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -2, -16), center.offset(16, 8, 16))) {
            if (level.getBlockState(pos).is(Blocks.CHEST)) level.removeBlockEntity(pos);
            level.setBlock(pos, state, 2);
        }
    }

    private static void use(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(CENTER);
        helper.getBlockState(CENTER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    private static int items(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(3)).size();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
