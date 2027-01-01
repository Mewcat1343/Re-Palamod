package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.block.RedstoneObsidianBlock;
import net.mew.repalamod.content.block.XpBushBlock;
import net.mew.repalamod.content.compass.DungeonLog;
import net.mew.repalamod.content.compass.MetalCompassItem;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.portal.MetalPortalBlock;
import net.mew.repalamod.content.portal.PortalFrame;
import net.mew.repalamod.content.portal.PortalMetal;
import net.mew.repalamod.content.safe.SafeBlock;
import net.mew.repalamod.content.safe.SafeBlockEntity;
import net.mew.repalamod.content.totem.FertilityTotemEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Safes, portals, fast hopper, bush, saplings and redstone obsidian. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class BuildingTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void safeKnowsItsOwner(GameTestHelper helper) {
        FakePlayer owner = player(helper, "SafeOwner"), thief = player(helper, "SafeThief");
        BlockPos pos = helper.absolutePos(CENTER);
        helper.setBlock(CENTER, ModBlocks.SAFE.get());
        BlockState state = helper.getBlockState(CENTER);
        check(SafeBlock.mayOpen(thief, helper.getLevel(), pos), "a safe without owner is open to all");
        state.getBlock().setPlacedBy(helper.getLevel(), pos, state, owner, ItemStack.EMPTY);
        check(SafeBlock.mayOpen(owner, helper.getLevel(), pos) && !SafeBlock.mayOpen(thief, helper.getLevel(), pos), "wrong lock");

        SafeBlockEntity safe = (SafeBlockEntity) helper.getBlockEntity(CENTER);
        safe.setItem(0, new ItemStack(Items.DIAMOND, 5));
        check(safe.getContainerSize() == 27, "size " + safe.getContainerSize());
        thief.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        check(state.getDestroyProgress(thief, helper.getLevel(), pos) == 0, "a thief digs it");
        thief.gameMode.destroyBlock(pos);
        helper.assertBlockPresent(ModBlocks.SAFE.get(), CENTER);
        helper.getLevel().explode(null, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 6, Level.ExplosionInteraction.BLOCK);
        helper.assertBlockPresent(ModBlocks.SAFE.get(), CENTER);

        SafeBlockEntity copy = new SafeBlockEntity(pos, state);
        copy.load(safe.saveWithoutMetadata());
        check(owner.getUUID().equals(copy.owner()) && copy.getItem(0).getCount() == 5, "forgotten once saved");
        check(!safe.getUpdateTag().contains("Items"), "the content is sent to everyone");

        Factions factions = Factions.of(helper.getLevel().getServer());
        factions.create(owner, "SafeTest");
        factions.invite(owner, thief);
        factions.join(thief, "SafeTest");
        Faction faction = factions.of(thief);
        check(faction != null && SafeBlock.mayOpen(thief, helper.getLevel(), pos), "closed to a member");
        factions.leave(thief);
        factions.disband(owner);

        helper.setBlock(CENTER.below(), Blocks.HOPPER);
        helper.runAfterDelay(30, () -> {
            check(safe.getItem(0).getCount() == 5, "a hopper robbed it");
            owner.gameMode.destroyBlock(pos);
            helper.assertBlockPresent(Blocks.AIR, CENTER);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void portalsLeadToEachOther(GameTestHelper helper) {
        BlockPos near = new BlockPos(4, 2, 1), far = new BlockPos(4, 2, 7);
        FakePlayer player = player(helper, "PortalMaker");
        ItemStack key = new ItemStack(ModItems.PORTAL_KEY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        for (BlockPos base : List.of(near, far)) {
            new PortalFrame(helper.absolutePos(base), Direction.Axis.X, PortalMetal.AMETHYST).build(helper.getLevel());
            use(helper, player, base.below());
            helper.assertBlockPresent(ModBlocks.METAL_PORTAL.get(), base.above(2).east());
        }
        check(!key.hasTag() || !key.getTag().contains("First"), "the key still remembers");
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, near);
        helper.runAfterDelay(5, () -> {
            check(pig.position().distanceTo(Vec3.atBottomCenterOf(helper.absolutePos(far))) < 2.5, "did not cross: " + pig.position());
            // an open frame puts the portal out
            helper.setBlock(near.above(3), Blocks.AIR);
            helper.assertBlockPresent(Blocks.AIR, near);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void endiumPortalNeedsItsCorners(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(CENTER);
        PortalFrame frame = new PortalFrame(base, Direction.Axis.Z, PortalMetal.ENDIUM);
        frame.build(helper.getLevel());
        check(frame.equals(PortalFrame.around(helper.getLevel(), base.above(3))), "not seen");
        helper.setBlock(CENTER.above(3), ModBlocks.ENDIUM_PORTAL_BLOCK.get());
        check(PortalFrame.around(helper.getLevel(), base) == null, "works without its heart");
        frame.build(helper.getLevel());
        frame.light(helper.getLevel());
        check(helper.getBlockState(CENTER).getValue(MetalPortalBlock.AXIS) == Direction.Axis.Z, "wrong way");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void paladiumHopperIsFast(GameTestHelper helper) {
        for (int i = 0; i < 2; i++) {
            BlockPos hopper = CENTER.east(i * 2 - 1);
            helper.setBlock(hopper.below(), Blocks.BARREL);
            helper.setBlock(hopper, (i == 0 ? Blocks.HOPPER : ModBlocks.PALADIUM_HOPPER.get()).defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
            ((Container) helper.getBlockEntity(hopper)).setItem(0, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.runAfterDelay(64, () -> {
            int slow = ((Container) helper.getBlockEntity(CENTER.west().below())).countItem(Items.COBBLESTONE), fast = ((Container) helper.getBlockEntity(CENTER.east().below())).countItem(Items.COBBLESTONE);
            check(slow >= 7 && fast >= slow * 3, slow + " and " + fast);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void totemFeedsTheFieldWithPaladium(GameTestHelper helper) {
        FakePlayer player = player(helper, "Farmer");
        helper.setBlock(CENTER, ModBlocks.FERTILITY_TOTEM.get());
        BlockPos wheat = CENTER.east(2), eggplant = CENTER.west(2);
        helper.setBlock(wheat.below(), Blocks.FARMLAND);
        helper.setBlock(wheat, Blocks.WHEAT);
        helper.setBlock(eggplant.below(), ModBlocks.FERTILE_SOIL.get());
        helper.setBlock(eggplant, ModBlocks.EGGPLANT_CROP.get());
        FertilityTotemEntity totem = (FertilityTotemEntity) helper.getBlockEntity(CENTER);
        totem.grow(helper.getLevel());
        check(helper.getBlockState(wheat).getValue(CropBlock.AGE) == 0, "grows without paladium");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_INGOT.get(), 3));
        helper.useBlock(CENTER, player);
        check(totem.fuel() == 1 && player.getMainHandItem().getCount() == 2, "fuel " + totem.fuel());
        totem.grow(helper.getLevel());
        int grain = helper.getBlockState(wheat).getValue(CropBlock.AGE), modded = helper.getBlockState(eggplant).getValue(CropBlock.AGE);
        check(grain >= 1 && grain <= 2 && (modded == 2 || modded == 4), grain + " and " + modded);
        for (int i = 0; i < 8; i++) totem.grow(helper.getLevel());
        check(helper.getBlockState(wheat).getValue(CropBlock.AGE) == 7 && totem.fuel() == 1, "not ripe");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bushAndObsidianAnswerAClick(GameTestHelper helper) {
        FakePlayer player = player(helper, "Gardener");
        helper.setBlock(CENTER, ModBlocks.XP_BUSH.get().defaultBlockState().setValue(XpBushBlock.AGE, 3));
        helper.useBlock(CENTER, player);
        check(helper.getBlockState(CENTER).getValue(XpBushBlock.AGE) == 2, "still ripe");
        helper.assertItemEntityPresent(net.mew.repalamod.registry.ModItems.XP_BERRY.get(), CENTER, 3);
        BlockPos stone = CENTER.east(2);
        helper.setBlock(stone, ModBlocks.REDSTONE_OBSIDIAN.get());
        helper.setBlock(stone.above(), Blocks.REDSTONE_LAMP);
        helper.useBlock(stone, player);
        check(helper.getBlockState(stone).getValue(RedstoneObsidianBlock.POWERED), "off");
        check(helper.getLevel().hasNeighborSignal(helper.absolutePos(stone.above())), "no signal");
        helper.killAllEntities();
        helper.succeed();
    }

    /** A tree is larger than the test area: it grows high above it and is taken away. */
    @GameTest(template = "empty")
    public static void everySaplingGrows(GameTestHelper helper) {
        BlockPos ground = helper.absolutePos(CENTER).above(60);
        for (var sapling : List.of(ModBlocks.OSTRYA_SAPLING, ModBlocks.MAPLE_SAPLING, ModBlocks.JACARANDA_SAPLING, ModBlocks.JUDEECERCIS_SAPLING, ModBlocks.WATER_BIRCH_SAPLING)) {
            boolean grown = false;
            for (int i = 0; i < 20 && !grown; i++) {
                helper.getLevel().setBlock(ground, Blocks.DIRT.defaultBlockState(), 2);
                helper.getLevel().setBlock(ground.above(), sapling.get().defaultBlockState().setValue(SaplingBlock.STAGE, 1), 2);
                ((SaplingBlock) sapling.get()).advanceTree(helper.getLevel(), ground.above(), helper.getLevel().getBlockState(ground.above()), helper.getLevel().random);
                grown = !helper.getLevel().getBlockState(ground.above()).is(sapling.get());
            }
            check(grown, sapling.getId() + " does not grow");
            for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-10, 0, -10), ground.offset(10, 30, 10))) if (!helper.getLevel().isEmptyBlock(pos)) helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compassesFindWhatTheySeek(GameTestHelper helper) {
        FakePlayer player = player(helper, "Explorer");
        BlockPos here = player.blockPosition(), near = here.east(100_000), far = here.east(100_000).south(30);
        ItemStack home = new ItemStack(ModItems.AMETHYST_COMPASS.get()), dungeon = new ItemStack(ModItems.PALADIUM_COMPASS.get());
        ((MetalCompassItem) home.getItem()).seek(home, player);
        check(MetalCompassItem.target(home).pos().equals(helper.getLevel().getSharedSpawnPos()), "lost: " + MetalCompassItem.target(home));
        DungeonLog.note(helper.getLevel(), far);
        DungeonLog.note(helper.getLevel(), near);
        player.setPos(Vec3.atCenterOf(near));
        ((MetalCompassItem) dungeon.getItem()).seek(dungeon, player);
        check(MetalCompassItem.target(dungeon).pos().equals(near), "not the closest: " + MetalCompassItem.target(dungeon));
        player.setItemInHand(InteractionHand.MAIN_HAND, dungeon);
        dungeon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(MetalCompassItem.target(dungeon).pos().equals(far), "not the next one");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, FakePlayer player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static FakePlayer player(GameTestHelper helper, String name) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.north(2))));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
