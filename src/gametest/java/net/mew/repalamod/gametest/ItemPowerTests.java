package net.mew.repalamod.gametest;

import net.mew.repalamod.content.explosive.ModTntEntity;
import net.mew.repalamod.content.gadget.FinderItem;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.gadget.SwitchableItem;
import net.mew.repalamod.content.lucky.LuckyBlock;
import net.mew.repalamod.content.lucky.LuckyDrawerBlock;
import net.mew.repalamod.content.machine.CobblebreakerBlock;
import net.mew.repalamod.content.machine.CobblebreakerBlockEntity;
import net.mew.repalamod.content.machine.DrawbridgeBlock;
import net.mew.repalamod.content.machine.DrawbridgeBlockEntity;
import net.mew.repalamod.content.machine.TankBlockEntity;
import net.mew.repalamod.content.wither.WitherGemItem;
import net.mew.repalamod.content.wither.WitherKind;
import net.mew.repalamod.content.wither.WitherUpgradeItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class ItemPowerTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    /** Crops need light, and the test server has no sky light. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void seedplanterSowsItsSquareAndUsesTheSeeds(GameTestHelper helper) {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) helper.setBlock(CENTER.offset(x, 3, z), Blocks.GLOWSTONE);
        helper.startSequence().thenWaitUntil(() -> check(helper.getLevel().getRawBrightness(helper.absolutePos(CENTER.offset(3, 1, 3)), 0) >= 8, "dark")).thenIdle(20).thenExecute(() -> sow(helper));
    }

    private static void sow(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, 0, -2), CENTER.offset(2, 0, 2))) helper.setBlock(pos, Blocks.FARMLAND);
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack tool = new ItemStack(ModItems.AMETHYST_SEEDPLANTER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.WHEAT_SEEDS, 20));
        BlockPos clicked = helper.absolutePos(CENTER);
        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(clicked), Direction.UP, clicked, false)));
        int sown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, 1, -2), CENTER.offset(2, 1, 2))) {
            if (helper.getBlockState(pos).is(Blocks.WHEAT)) sown++;
        }
        check(sown == 9, sown + " blocks sown");
        check(player.getOffhandItem().getCount() == 11, player.getOffhandItem().getCount() + " seeds left");
        check(tool.getDamageValue() == 9, "tool damage " + tool.getDamageValue());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sticksGiveTheirPowerAndWear(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack speed = new ItemStack(ModItems.SPEED_STICK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, speed);
        speed.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(player.hasEffect(MobEffects.MOVEMENT_SPEED), "no speed");
        check(player.getCooldowns().isOnCooldown(speed.getItem()) && speed.getDamageValue() == 1, "no cooldown or wear");

        ItemStack heal = new ItemStack(ModItems.HEAL_STICK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, heal);
        heal.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(heal.getDamageValue() == 0, "used at full health");
        player.setHealth(10);
        heal.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(player.getHealth() == 16, "health " + player.getHealth());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void spongeTntSoaksWaterAndBreaksNothing(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, -1, -2), CENTER.offset(2, -1, 2))) helper.setBlock(pos, Blocks.STONE);
        BlockPos water = CENTER.offset(1, 0, 0);
        helper.setBlock(water, Blocks.WATER);
        light(helper, ModBlocks.SPONGE_TNT.get());
        helper.runAfterDelay(80, () -> {
            check(helper.getLevel().getFluidState(helper.absolutePos(water)).isEmpty(), "water left");
            helper.assertBlockPresent(Blocks.STONE, CENTER.below());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void kawaiiTntHurtsButBreaksNothing(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, -1, -2), CENTER.offset(2, -1, 2))) helper.setBlock(pos, Blocks.DIRT);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER.offset(1, 0, 1));
        light(helper, ModBlocks.KAWAII_TNT.get());
        helper.runAfterDelay(110, () -> {
            check(pig.getHealth() < pig.getMaxHealth(), "the pig is not hurt");
            helper.assertBlockPresent(Blocks.DIRT, CENTER.below());
            helper.killAllEntities();
            helper.succeed();
        });
    }

    private static void light(GameTestHelper helper, Block tnt) {
        BlockPos pos = helper.absolutePos(CENTER);
        tnt.defaultBlockState().onCaughtFire(helper.getLevel(), pos, null, null);
        check(!helper.getLevel().getEntitiesOfClass(ModTntEntity.class, new AABB(pos).inflate(1)).isEmpty(), "nothing lit");
    }

    @GameTest(template = "empty")
    public static void spikesHurtAndPoisonedObsidianPoisons(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER);
        BlockPos pos = helper.absolutePos(CENTER.below());
        step(helper, ModBlocks.PALADIUM_SPIKE_OBSIDIAN.get(), pos, pig);
        check(pig.getHealth() == pig.getMaxHealth() - 4, "health " + pig.getHealth());
        step(helper, ModBlocks.POISONOUS_OBSIDIAN.get(), pos, pig);
        check(pig.hasEffect(MobEffects.POISON), "not poisoned");
        pig.discard();
        helper.succeed();
    }

    private static void step(GameTestHelper helper, Block block, BlockPos pos, Pig pig) {
        block.stepOn(helper.getLevel(), pos, block.defaultBlockState(), pig);
    }

    @GameTest(template = "empty")
    public static void bowsAcceptTheArrowsAndTheyGiveThemselvesBack(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        for (RegistryObject<Item> id : List.of(ModItems.FROST_ARROW, ModItems.POISON_ARROW, ModItems.SLOWNESS_ARROW, ModItems.SWITCH_ARROW, ModItems.WITHER_ARROW)) {
            ItemStack stack = new ItemStack(id.get());
            check(((ProjectileWeaponItem) Items.BOW).getAllSupportedProjectiles().test(stack), id.getId() + " refused by the bow");
            CompoundTag saved = new CompoundTag();
            ((ArrowItem) id.get()).createArrow(helper.getLevel(), stack, player).addAdditionalSaveData(saved);
            check(ItemStack.of(saved.getCompound("Arrow")).is(id.get()), id.getId() + " becomes another arrow");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyLuckyBlockHasRewards(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        int found = 0;
        for (Block block : ForgeRegistries.BLOCKS) {
            ResourceLocation rewards = block instanceof LuckyBlock lucky ? lucky.rewards() : block instanceof LuckyDrawerBlock drawer ? drawer.rewards() : null;
            if (rewards == null) continue;
            found++;
            LuckyDrawerBlock.reward(helper.getLevel(), player, helper.absolutePos(CENTER), rewards);
            check(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(2)).isEmpty(), rewards + " gives nothing");
            helper.killAllEntities();
        }
        check(found == 17, found + " lucky blocks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void voidstoneOnlyWorksWhenOn(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stone = new ItemStack(ModItems.VOIDSTONE.get());
        player.getInventory().setItem(5, stone);
        BlockPos pos = helper.absolutePos(CENTER);
        for (boolean on : new boolean[] {false, true}) {
            SwitchableItem.set(stone, on);
            for (Item item : List.of(Items.COBBLESTONE, Items.DIAMOND)) {
                ItemEntity entity = new ItemEntity(helper.getLevel(), pos.getX(), pos.getY(), pos.getZ(), new ItemStack(item, 3));
                boolean destroyed = MinecraftForge.EVENT_BUS.post(new EntityItemPickupEvent(player, entity));
                check(destroyed == (on && item == Items.COBBLESTONE), item + " destroyed: " + destroyed + ", stone on: " + on);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tanksKeepTheirContentWhenBroken(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.GOLDEN_TANK.get());
        BlockPos pos = helper.absolutePos(CENTER);
        TankBlockEntity tank = (TankBlockEntity) helper.getBlockEntity(CENTER);
        int filled = tank.tank().fill(new FluidStack(Fluids.WATER, 99000), IFluidHandler.FluidAction.EXECUTE);
        check(filled == 35000, "capacity " + filled);
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(), pos, tank);
        check(drops.size() == 1 && drops.get(0).getTagElement("BlockEntityTag") != null, "drops " + drops);
        TankBlockEntity copy = new TankBlockEntity(pos, helper.getBlockState(CENTER));
        copy.load(drops.get(0).getTagElement("BlockEntityTag"));
        check(copy.tank().getFluidAmount() == 35000, "content lost");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cobblebreakerCrushesFasterWithAnUpgrade(GameTestHelper helper) {
        BlockPos other = CENTER.offset(2, 0, 0);
        helper.setBlock(CENTER, ModBlocks.COBBLEBREAKER.get());
        helper.setBlock(other, ModBlocks.COBBLEBREAKER.get());
        CobblebreakerBlockEntity plain = (CobblebreakerBlockEntity) helper.getBlockEntity(CENTER);
        CobblebreakerBlockEntity fast = (CobblebreakerBlockEntity) helper.getBlockEntity(other);
        plain.items.setStackInSlot(CobblebreakerBlockEntity.INPUT, new ItemStack(Items.COBBLESTONE, 64));
        fast.items.setStackInSlot(CobblebreakerBlockEntity.INPUT, new ItemStack(Items.COBBLESTONE, 64));
        fast.items.setStackInSlot(CobblebreakerBlockEntity.UPGRADE, new ItemStack(ModItems.PALADIUM_COBBLEBREAKER_UPGRADE.get()));
        helper.runAfterDelay(205, () -> {
            int a = 64 - plain.items.getStackInSlot(CobblebreakerBlockEntity.INPUT).getCount(), b = 64 - fast.items.getStackInSlot(CobblebreakerBlockEntity.INPUT).getCount();
            check(a >= 9 && a <= 11 && b >= 38 && b <= 42, "crushed " + a + " and " + b);
            int particles = 0;
            for (int slot = CobblebreakerBlockEntity.FIRST_OUTPUT; slot < CobblebreakerBlockEntity.SLOTS; slot++) particles += fast.items.getStackInSlot(slot).getCount();
            check(particles > 0, "no particles");
            check(helper.getBlockState(other).getValue(CobblebreakerBlock.UPGRADE) == CobblebreakerBlock.Upgrade.PALADIUM, "look of the upgrade");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void metalSpawnerTakesAnEggAndIsFound(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.ENDIUM_SPAWNER.get());
        BlockPos pos = helper.absolutePos(CENTER);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PIG_SPAWN_EGG, 2));
        helper.getBlockState(CENTER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        String saved = helper.getBlockEntity(CENTER).saveWithFullMetadata().toString();
        check(saved.contains("minecraft:pig") && saved.contains("repalamod:metal_spawner") && saved.contains("MinSpawnDelay:80s"), saved);
        check(player.getMainHandItem().getCount() == 1, "egg not used");
        check(((FinderItem) ModItems.SPAWNER_FINDER.get()).count(helper.getLevel(), new net.minecraft.world.level.ChunkPos(pos)) > 0, "spawner not found");
        FinderItem green = (FinderItem) ModItems.GREEN_UNCLAIM_FINDER.get();
        var chunk = new net.minecraft.world.level.ChunkPos(pos);
        int before = green.count(helper.getLevel(), chunk);
        helper.setBlock(CENTER, Blocks.CHEST);
        check(green.count(helper.getLevel(), chunk) == before + 1, "chest not counted");
        helper.setBlock(CENTER.east().below(), Blocks.GRASS_BLOCK);
        helper.setBlock(CENTER.east(), ModBlocks.HARPAGOPHYTUM.get());
        check(green.count(helper.getLevel(), chunk) == before, "the flower hides nothing");
        helper.setBlock(CENTER.east(), Blocks.AIR);
        helper.setBlock(CENTER, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void drawbridgeLaysItsBlocksAndTakesThemBack(GameTestHelper helper) {
        BlockPos bridge = new BlockPos(1, 2, 4);
        helper.setBlock(bridge, ModBlocks.DRAWBRIDGE.get().defaultBlockState().setValue(DrawbridgeBlock.FACING, Direction.EAST));
        DrawbridgeBlockEntity entity = (DrawbridgeBlockEntity) helper.getBlockEntity(bridge);
        check(!DrawbridgeBlockEntity.accepts(helper.getLevel(), helper.absolutePos(bridge), new ItemStack(Items.SAND))
                && !DrawbridgeBlockEntity.accepts(helper.getLevel(), helper.absolutePos(bridge), new ItemStack(Items.CHEST)), "sand or chest accepted");
        check(entity.items.getSlots() == 7 && entity.items.insertItem(0, new ItemStack(Items.STONE, 20), false).getCount() == 19, "more than one block in a slot");
        for (int i = 1; i < 3; i++) entity.items.insertItem(i, new ItemStack(Items.STONE), false);
        entity.items.insertItem(4, new ItemStack(Items.OAK_PLANKS), false);
        helper.setBlock(bridge.above(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(30, () -> {
            for (int i = 1; i <= 3; i++) helper.assertBlockPresent(Blocks.STONE, bridge.east(i));
            helper.assertBlockPresent(Blocks.AIR, bridge.east(4));
            helper.assertBlockPresent(Blocks.OAK_PLANKS, bridge.east(5));
            // One block is mined meanwhile: it must not come back.
            helper.setBlock(bridge.east(2), Blocks.AIR);
            helper.setBlock(bridge.above(), Blocks.AIR);
        });
        helper.runAfterDelay(60, () -> {
            for (int i = 1; i <= 5; i++) helper.assertBlockPresent(Blocks.AIR, bridge.east(i));
            check(entity.items.getStackInSlot(0).is(Items.STONE) && entity.items.getStackInSlot(1).isEmpty() && entity.items.getStackInSlot(2).is(Items.STONE)
                    && entity.items.getStackInSlot(4).is(Items.OAK_PLANKS), "not what was left came back");
            helper.succeed();
        });
    }

    /** The gem waits in the receptacle, wakes up at the end of its time, and only while its player is near. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aGemNeedsTimeInItsReceptacle(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.WITHER_RECEPTACLE.get());
        var player = new net.minecraftforge.common.util.FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "caller"));
        helper.getLevel().addNewPlayer(player);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(helper.absolutePos(CENTER.north(2)).getCenter());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.FUNNY_WITHER_GEM.get()));
        BlockPos pos = helper.absolutePos(CENTER);
        helper.getLevel().getBlockState(pos).use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.UP, pos, false));
        var entity = (net.mew.repalamod.content.wither.WitherReceptacleBlock.Entity) helper.getLevel().getBlockEntity(pos);
        check(entity.busy() && player.getMainHandItem().isEmpty(), "the gem did not go in");
        helper.runAfterDelay(40, () -> {
            check(entity.busy() && entity.left() < 80, "left " + entity.left());
            player.moveTo(helper.absolutePos(CENTER).getCenter().add(0, 40, 0));
        });
        int[] left = new int[1];
        helper.runAfterDelay(45, () -> left[0] = entity.left());
        helper.runAfterDelay(65, () -> {
            check(entity.left() == left[0], "it went on without its player");
            player.moveTo(helper.absolutePos(CENTER.north(2)).getCenter());
        });
        helper.runAfterDelay(135, () -> {
            var withers = helper.getLevel().getEntitiesOfClass(WitherBoss.class, new net.minecraft.world.phys.AABB(pos).inflate(4));
            check(!entity.busy() && withers.size() == 1 && WitherKind.of(withers.get(0)) == WitherKind.FUNNY, "withers " + withers.size() + ", left " + entity.left());
            withers.forEach(net.minecraft.world.entity.Entity::discard);
            helper.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void witherKindsKeepTheirRules(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CENTER);
        for (WitherKind kind : WitherKind.values()) {
            WitherBoss wither = WitherGemItem.summon(helper.getLevel(), pos, kind);
            check(wither != null && WitherKind.of(wither) == kind && wither.getMaxHealth() == kind.health, kind + " not summoned");
            boolean gentle = kind == WitherKind.PASSIVE || kind == WitherKind.FUNNY;
            check(ForgeEventFactory.getMobGriefingEvent(helper.getLevel(), wither) != gentle, kind + " griefing");
            Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER.offset(2, 0, 2));
            wither.setTarget(pig);
            check((wither.getTarget() == null) == (kind == WitherKind.PASSIVE), kind + " target");
            check(WitherUpgradeItem.Upgrade.RESISTANCE.apply(wither) && !WitherUpgradeItem.Upgrade.RESISTANCE.apply(wither), "upgrade not limited to one");
            check(wither.getArmorValue() == 12, "armor " + wither.getArmorValue());
            wither.discard();
            pig.discard();
        }
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
