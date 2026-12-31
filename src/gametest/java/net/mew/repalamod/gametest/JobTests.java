package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.JobEvents;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class JobTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void minerIsPaidForOresNotForSilkTouch(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, pickaxe);
        breaks(helper, player, Blocks.STONE.defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == 0, "paid for stone");
        breaks(helper, player, ModBlocks.PALADIUM_ORE.get().defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == 25, "paladium pays " + Jobs.experience(player, Job.MINER));
        breaks(helper, player, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == 40, "diamond pays " + (Jobs.experience(player, Job.MINER) - 25));
        pickaxe.enchant(Enchantments.SILK_TOUCH, 1);
        breaks(helper, player, Blocks.DIAMOND_ORE.defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == 40, "paid with silk touch");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void farmerIsPaidForRipeCropsOnly(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.setBlock(CENTER.below(), Blocks.FARMLAND);
        breaks(helper, player, Blocks.WHEAT.defaultBlockState());
        check(Jobs.experience(player, Job.FARMER) == 0, "paid for a seedling");
        breaks(helper, player, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        breaks(helper, player, ((CropBlock) ModBlocks.KIWANO_CROP.get()).getStateForAge(7));
        check(Jobs.experience(player, Job.FARMER) == 7, "wheat and kiwano pay " + Jobs.experience(player, Job.FARMER));
        done(helper);
    }

    @GameTest(template = "empty")
    public static void hunterHitsHarderWithLevels(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        zombie.hurt(player.damageSources().playerAttack(player), 10);
        float first = 20 - zombie.getHealth();
        Jobs.give(player, Job.HUNTER, Job.total(Job.MAX_LEVEL));
        zombie.setHealth(20);
        zombie.invulnerableTime = 0;
        zombie.hurt(player.damageSources().playerAttack(player), 10);
        check(Math.abs(20 - zombie.getHealth() - first * 1.19F) < 0.01F, first + " became " + (20 - zombie.getHealth()));
        ServerPlayer beginner = player(helper);
        zombie.invulnerableTime = 0;
        zombie.hurt(beginner.damageSources().playerAttack(beginner), 100);
        check(Jobs.experience(beginner, Job.HUNTER) == 7, "a zombie pays " + Jobs.experience(beginner, Job.HUNTER));
        done(helper);
    }

    @GameTest(template = "empty")
    public static void alchemistIsPaidOncePerPotion(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack potion = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS);
        ForgeEventFactory.onPlayerBrewedPotion(player, potion);
        ForgeEventFactory.onPlayerBrewedPotion(player, potion);
        ForgeEventFactory.onPlayerBrewedPotion(player, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD));
        check(Jobs.experience(player, Job.ALCHEMIST) == 12, "paid " + Jobs.experience(player, Job.ALCHEMIST));
        Jobs.give(player, Job.ALCHEMIST, Job.total(11));
        ItemStack drunk = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS);
        drunk.finishUsingItem(helper.getLevel(), player);
        ForgeEventFactory.onItemUseFinish(player, drunk.isEmpty() ? potion : drunk, 0, ItemStack.EMPTY);
        check(player.getEffect(MobEffects.MOVEMENT_SPEED) == null || player.getEffect(MobEffects.MOVEMENT_SPEED).getDuration() == 3600 * 130 / 100, "speed lasts " + player.getEffect(MobEffects.MOVEMENT_SPEED));
        done(helper);
    }

    @GameTest(template = "empty")
    public static void levelsFollowTheCurveAndGiveGifts(GameTestHelper helper) {
        for (int level = 1; level <= Job.MAX_LEVEL; level++) {
            check(Job.levelOf(Job.total(level)) == level && (level == 1 || Job.levelOf(Job.total(level) - 1) == level - 1), "level " + level + " at " + Job.total(level));
        }
        ServerPlayer player = player(helper);
        Jobs.give(player, Job.MINER, Job.total(Job.MAX_LEVEL) + 5000);
        check(Jobs.level(player, Job.MINER) == Job.MAX_LEVEL && Job.progress(Jobs.experience(player, Job.MINER)) == 1.0F, "level " + Jobs.level(player, Job.MINER));
        check(player.getInventory().countItem(ModItems.GIFT.get()) == 6 && player.getInventory().countItem(ModItems.LEGENDARY_STONE_RANDOM.get()) == 1, "gifts " + player.getInventory().countItem(ModItems.GIFT.get()));
        FakePlayer reborn = player(helper);
        reborn.restoreFrom(player, false);
        check(Jobs.level(reborn, Job.MINER) == Job.MAX_LEVEL, "lost at death");
        done(helper);
    }

    private static void breaks(GameTestHelper helper, ServerPlayer player, net.minecraft.world.level.block.state.BlockState state) {
        helper.setBlock(CENTER, state);
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "worker"));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER.north())));
        return player;
    }

    private static void done(GameTestHelper helper) {
        helper.killAllEntities();
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
