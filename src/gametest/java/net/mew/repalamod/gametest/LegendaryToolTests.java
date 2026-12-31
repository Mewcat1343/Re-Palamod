package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.grapple.GrappleEntity;
import net.mew.repalamod.content.legendary.GodPickaxeItem;
import net.mew.repalamod.content.legendary.LuckySwordItem;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Pickaxe of the gods, lucky sword, gauntlets and grapples. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class LegendaryToolTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void godPickaxeGrows(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack pickaxe = new ItemStack(ModItems.GOD_PICKAXE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        check(!pickaxe.isDamageableItem() && GodPickaxeItem.level(pickaxe) == 1, "level " + GodPickaxeItem.level(pickaxe));
        float slow = pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState());
        GodPickaxeItem.setMined(pickaxe, GodPickaxeItem.needed(2) - 1);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.east(3))));
        helper.setBlock(CENTER, Blocks.STONE);
        check(player.gameMode.destroyBlock(helper.absolutePos(CENTER)), "not mined");
        check(GodPickaxeItem.level(pickaxe) == 2 && pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState()) > slow, "does not grow");
        for (int level = 1; level <= GodPickaxeItem.MAX_LEVEL; level++) {
            GodPickaxeItem.setMined(pickaxe, GodPickaxeItem.needed(level));
            check(GodPickaxeItem.level(pickaxe) == level, "wrong step " + level);
        }
        check(pickaxe.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE) == 3, "no luck");

        GodPickaxeItem.setMined(pickaxe, GodPickaxeItem.needed(5));
        Slot slot = new Slot(new SimpleContainer(pickaxe), 0, 0, 0);
        ItemStack wide = new ItemStack(ModItems.GOD_WIDE_UPGRADE.get()), smelt = new ItemStack(ModItems.GOD_SMELT_UPGRADE.get(), 2);
        check(wide.overrideStackedOnOther(slot, ClickAction.SECONDARY, player) && wide.getCount() == 1, "too young for the great hole");
        check(smelt.overrideStackedOnOther(slot, ClickAction.SECONDARY, player) && smelt.getCount() == 1, "smelting refused");
        smelt.overrideStackedOnOther(slot, ClickAction.SECONDARY, player);
        check(smelt.getCount() == 1, "smelting taken twice");
        helper.setBlock(CENTER, Blocks.IRON_ORE);
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        helper.assertItemEntityPresent(Items.IRON_INGOT, CENTER, 2);

        GodPickaxeItem.setMined(pickaxe, GodPickaxeItem.needed(15));
        wide.overrideStackedOnOther(slot, ClickAction.SECONDARY, player);
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(0, -1, -1), CENTER.offset(0, 1, 1))) helper.setBlock(pos, Blocks.STONE);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.east(3).below())));
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(0, -1, -1), CENTER.offset(0, 1, 1))) check(helper.getBlockState(pos).isAir(), "left " + pos);
        helper.killAllEntities();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void luckySwordDrawsItsStrength(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack sword = new ItemStack(ModItems.LUCKY_SWORD.get());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        Set<Integer> seen = new HashSet<>();
        Set<Double> damages = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            sword.getItem().hurtEnemy(sword, zombie, player);
            seen.add(LuckySwordItem.luck(sword));
            damages.add(sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).iterator().next().getAmount());
        }
        check(seen.size() == 4 && damages.size() == 4, "luck " + seen + " damage " + damages);
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gauntletsStrikeAndUseTheStones(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setOnGround(true);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        ItemStack endium = new ItemStack(ModItems.ENDIUM_GAUNTLET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, endium);
        endium.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(zombie.getHealth() < zombie.getMaxHealth() && player.getCooldowns().isOnCooldown(endium.getItem()), "no shock");
        zombie.discard();

        ItemStack infinite = new ItemStack(ModItems.INFINITE_GAUNTLET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, infinite);
        player.setShiftKeyDown(true);
        for (int i = 0; i < 4; i++) infinite.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        infinite.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(player.hasEffect(net.mew.repalamod.registry.ModEffects.SULFURIC_PROTECTION.get()), "no power");
        player.removeAllEffects();
        infinite.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(!player.hasEffect(net.mew.repalamod.registry.ModEffects.SULFURIC_PROTECTION.get()), "the stone does not rest");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void grappleCatchesABlock(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (int y = 1; y < 5; y++) for (int z = 2; z < 7; z++) helper.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 4))));
        player.setYRot(-90);
        player.setXRot(0);
        ItemStack hook = new ItemStack(ModItems.GRAPPLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hook);
        hook.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(10, () -> {
            GrappleEntity rope = GrappleEntity.of(player);
            check(rope != null && rope.isHooked() && !rope.isWeb(), "not hooked " + rope);
            hook.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            check(GrappleEntity.of(player) == null && hook.getDamageValue() == 1, "does not let go");
            ItemStack glove = new ItemStack(ModItems.SPIDER_GLOVE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, glove);
            glove.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        });
        helper.runAfterDelay(20, () -> {
            GrappleEntity rope = GrappleEntity.of(player);
            check(rope != null && rope.isHooked() && rope.isWeb(), "no web");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        helper.runAfterDelay(25, () -> {
            check(GrappleEntity.of(player) == null, "the rope stays without the glove");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void pocketGolemIsPeaceful(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack golem = new ItemStack(ModItems.GOLEM_SPAWNER.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, golem);
        golem.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        var golems = helper.getLevel().getEntitiesOfClass(IronGolem.class, new AABB(helper.absolutePos(CENTER)).inflate(5));
        check(golems.size() == 1 && golems.get(0).isPlayerCreated() && golem.getCount() == 1, "golems " + golems.size());
        golems.get(0).discard();
        helper.succeed();
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tools"));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.north(2))));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
