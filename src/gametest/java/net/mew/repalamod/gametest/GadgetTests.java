package net.mew.repalamod.gametest;

import net.mew.repalamod.content.gadget.HangGliderItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEffects;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class GadgetTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void captureStoneCarriesACreature(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        ServerPlayer player = player(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER);
        pig.setHealth(3.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAPTURE_SWORD.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.CAPTURE_STONE.get()));
        pig.setCustomName(net.minecraft.network.chat.Component.literal("Rosette"));
        pig.hurt(player.damageSources().playerAttack(player), 100.0F);
        ItemStack full = player.getOffhandItem();
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, full);
        check(pig.isRemoved() && full.is(ModItems.CAPTURE_STONE.get()) && full.hasTag(), "not captured: " + full);
        BlockPos ground = helper.absolutePos(CENTER.below());
        full.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
        var pigs = helper.getLevel().getEntitiesOfClass(Pig.class, new AABB(ground.above()).inflate(1));
        check(pigs.size() == 1 && pigs.get(0).getHealth() == pigs.get(0).getMaxHealth() && pigs.get(0).hasCustomName() && player.getMainHandItem().isEmpty(), pigs.size() + " pigs freed");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void captureSwordGivesEggs(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAPTURE_SWORD.get()));
        for (int i = 0; i < 60; i++) helper.spawnWithNoFreeWill(EntityType.PIG, CENTER).hurt(player.damageSources().playerAttack(player), 100.0F);
        int eggs = items(helper, Items.PIG_SPAWN_EGG);
        check(eggs > 1 && eggs < 40, eggs + " eggs for 60 pigs");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void purifiteRemovesBadEffectsOnly(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 900));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 900));
        use(player, ModItems.IMPERFECT_PURIFITE);
        check(player.hasEffect(MobEffects.POISON) && !player.hasEffect(MobEffects.WEAKNESS), "the longest one first");
        use(player, ModItems.PERFECT_PURIFITE);
        check(!player.hasEffect(MobEffects.POISON) && player.hasEffect(MobEffects.MOVEMENT_SPEED), "effects left");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void radiosReachTheMonsters(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.offset(3, 0, 0));
        use(player, ModItems.RADIO);
        use(player, ModItems.PARALYZING_RADIO);
        MobEffect paralysis = ModEffects.PARALYSIS.get();
        check(zombie.hasEffect(paralysis) && zombie.getEffect(paralysis).getDuration() > 5900 && !player.hasEffect(paralysis), "effects");
        use(player, ModItems.INFERNAL_KNOCKER);
        check(zombie.isOnFire() && zombie.getDeltaMovement().horizontalDistance() > 0.3, "not thrown back: " + zombie.getDeltaMovement());
        done(helper);
    }

    @GameTest(template = "empty")
    public static void launcherSpendsASplashPotion(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getInventory().setItem(9, new ItemStack(Items.SPLASH_POTION));
        use(player, ModItems.POTION_LAUNCHER);
        check(player.getInventory().getItem(9).isEmpty(), "potion kept");
        check(!helper.getLevel().getEntitiesOfClass(ThrownPotion.class, player.getBoundingBox().inflate(4)).isEmpty(), "nothing thrown");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void bucketDrinksTheLiquids(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.setBlock(CENTER.offset(1, 0, 0), Blocks.WATER);
        helper.setBlock(CENTER.offset(0, 0, 2), Blocks.LAVA);
        use(player, ModItems.EXTRAPOLATED_BUCKET);
        check(helper.getBlockState(CENTER.offset(1, 0, 0)).isAir() && helper.getBlockState(CENTER.offset(0, 0, 2)).isAir(), "liquid left");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void mysticalBookshelfIsWorthThree(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.MYSTICAL_BOOKSHELF.get());
        check(helper.getBlockState(CENTER).getEnchantPowerBonus(helper.getLevel(), helper.absolutePos(CENTER)) == 3.0F, "power");
        done(helper);
    }

    /** Closed, it falls like a stone; opened by a click, it glides and forgets the fall. */
    @GameTest(template = "empty")
    public static void hangGliderIsSwitchedByAClick(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack glider = new ItemStack(ModItems.HANG_GLIDER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, glider);
        player.setOnGround(false);
        for (boolean open : new boolean[] {false, true, false}) {
            if (HangGliderItem.isOpen(glider) != open) glider.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            check(HangGliderItem.isOpen(glider) == open, "open: " + !open);
            player.setDeltaMovement(0, -1, 0);
            player.fallDistance = 20;
            glider.inventoryTick(helper.getLevel(), player, 0, true);
            check(player.getDeltaMovement().y == (open ? -0.12 : -1) && player.fallDistance == (open ? 0 : 20), open + ": " + player.getDeltaMovement() + ", " + player.fallDistance);
        }
        check(!HangGliderItem.showsSail(player, glider), "a sail nobody asked for");
        done(helper);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "gadget"));
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(CENTER));
        player.setPos(at.x, at.y, at.z);
        return player;
    }

    private static void use(ServerPlayer player, RegistryObject<Item> item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item.get()));
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    private static int items(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(4)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void done(GameTestHelper helper) {
        helper.killAllEntities();
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
