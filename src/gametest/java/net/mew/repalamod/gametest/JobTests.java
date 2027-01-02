package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.JobEvents;
import net.mew.repalamod.content.job.JobLocks;
import net.mew.repalamod.content.job.JobSources;
import net.mew.repalamod.content.job.JobTable;
import net.mew.repalamod.content.job.JobTokens;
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
        check(Jobs.experience(player, Job.MINER) == 0, "paid for paladium before the eighth level");
        breaks(helper, player, Blocks.COAL_ORE.defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == 9, "coal pays " + Jobs.experience(player, Job.MINER));
        int start = Job.total(8);
        Jobs.addLevels(player, Job.MINER, 7);
        breaks(helper, player, ModBlocks.PALADIUM_ORE.get().defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == start + 64, "paladium pays " + Jobs.experience(player, Job.MINER));
        breaks(helper, player, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == start + 114, "diamond pays " + (Jobs.experience(player, Job.MINER) - start - 64));
        pickaxe.enchant(Enchantments.SILK_TOUCH, 1);
        breaks(helper, player, Blocks.DIAMOND_ORE.defaultBlockState());
        check(Jobs.experience(player, Job.MINER) == start + 114, "paid with silk touch");
        done(helper);
    }

    /** One every three to five levels, spent once, and never twice for the same levels. */
    @GameTest(template = "empty")
    public static void tokensComeWithTheLevels(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Jobs.addLevels(player, Job.MINER, 19);
        var tokens = Jobs.tokens(player);
        check(tokens.size() >= 3 && tokens.size() <= 6, tokens.size() + " tokens for twenty levels");
        int before = 1;
        for (var token : tokens) {
            check(token.job() == Job.MINER && token.level() - before >= 2 && token.level() - before <= 5, "a token at " + token.level() + " after " + before);
            check(token.money() >= 500 && !token.item().isEmpty(), "an empty card at " + token.level());
            before = token.level();
        }
        Jobs.addLevels(player, Job.MINER, -10);
        Jobs.addLevels(player, Job.MINER, 10);
        check(Jobs.tokens(player).size() == tokens.size(), "the same levels give tokens twice");

        var token = tokens.get(0);
        player.getInventory().clearContent();
        JobTokens.spend(player, token.seed(), JobTokens.Card.ITEM.ordinal());
        ItemStack gift = token.item();
        check(player.getInventory().countItem(gift.getItem()) == gift.getCount(), "the item was not given");
        check(Jobs.tokens(player).size() == tokens.size() - 1, "the token was not taken");
        JobTokens.spend(player, token.seed(), JobTokens.Card.ITEM.ordinal());
        check(player.getInventory().countItem(gift.getItem()) == gift.getCount(), "the same token was spent twice");
        int experience = Jobs.experience(player, Job.MINER);
        Jobs.addLevels(player, Job.MINER, -15);
        int low = Jobs.experience(player, Job.MINER);
        JobTokens.spend(player, tokens.get(1).seed(), JobTokens.Card.EXPERIENCE.ordinal());
        check(Jobs.experience(player, Job.MINER) > low && low < experience, "no experience given");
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
        check(Jobs.experience(player, Job.FARMER) == 4, "wheat pays " + Jobs.experience(player, Job.FARMER));
        Jobs.addLevels(player, Job.FARMER, 9);
        breaks(helper, player, ((CropBlock) ModBlocks.KIWANO_CROP.get()).getStateForAge(7));
        breaks(helper, player, Blocks.PUMPKIN.defaultBlockState());
        check(Jobs.experience(player, Job.FARMER) == Job.total(10) + 18, "a kiwano and a placed pumpkin pay " + (Jobs.experience(player, Job.FARMER) - Job.total(10)));
        done(helper);
    }

    @GameTest(template = "empty")
    public static void hunterHitsHarderWithLevels(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        zombie.hurt(player.damageSources().playerAttack(player), 10);
        float first = 20 - zombie.getHealth();
        Jobs.give(player, Job.HUNTER, Job.total(Job.maxLevel()));
        zombie.setHealth(20);
        zombie.invulnerableTime = 0;
        zombie.hurt(player.damageSources().playerAttack(player), 10);
        check(Math.abs(20 - zombie.getHealth() - first * 1.19F) < 0.01F, first + " became " + (20 - zombie.getHealth()));
        ServerPlayer beginner = player(helper);
        Jobs.give(beginner, Job.HUNTER, Job.total(3));
        zombie.invulnerableTime = 0;
        zombie.hurt(beginner.damageSources().playerAttack(beginner), 100);
        check(Jobs.experience(beginner, Job.HUNTER) == Job.total(3) + 14, "a zombie pays " + (Jobs.experience(beginner, Job.HUNTER) - Job.total(3)));
        done(helper);
    }

    @GameTest(template = "empty")
    public static void alchemistIsPaidOncePerPotion(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack potion = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS);
        ForgeEventFactory.onPlayerBrewedPotion(player, potion);
        ForgeEventFactory.onPlayerBrewedPotion(player, potion);
        ForgeEventFactory.onPlayerBrewedPotion(player, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD));
        check(Jobs.experience(player, Job.ALCHEMIST) == 25, "paid " + Jobs.experience(player, Job.ALCHEMIST));
        Jobs.give(player, Job.ALCHEMIST, Job.total(11));
        ItemStack drunk = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS);
        drunk.finishUsingItem(helper.getLevel(), player);
        ForgeEventFactory.onItemUseFinish(player, drunk.isEmpty() ? potion : drunk, 0, ItemStack.EMPTY);
        check(player.getEffect(MobEffects.MOVEMENT_SPEED) == null || player.getEffect(MobEffects.MOVEMENT_SPEED).getDuration() == 3600 * 130 / 100, "speed lasts " + player.getEffect(MobEffects.MOVEMENT_SPEED));
        done(helper);
    }

    @GameTest(template = "empty")
    public static void levelsFollowTheCurveAndGiveGifts(GameTestHelper helper) {
        for (int level = 1; level <= Job.maxLevel(); level++) {
            check(Job.levelOf(Job.total(level)) == level && (level == 1 || Job.levelOf(Job.total(level) - 1) == level - 1), "level " + level + " at " + Job.total(level));
        }
        ServerPlayer player = player(helper);
        Jobs.give(player, Job.MINER, Job.total(Job.maxLevel()) + 5000);
        check(Jobs.level(player, Job.MINER) == Job.maxLevel() && Job.progress(Jobs.experience(player, Job.MINER)) == 1.0F, "level " + Jobs.level(player, Job.MINER));
        // some of the gifts do not fit in the inventory
        check(player.getInventory().countItem(ModItems.PALADIUM_INGOT.get()) >= 64, "ingots " + player.getInventory().countItem(ModItems.PALADIUM_INGOT.get()));
        FakePlayer reborn = player(helper);
        reborn.restoreFrom(player, false);
        check(Jobs.level(reborn, Job.MINER) == Job.maxLevel(), "lost at death");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void theTableNamesRealItemsAndLocksThem(GameTestHelper helper) {
        check(JobTable.unknown().isEmpty(), "unknown " + JobTable.unknown());
        for (JobSources.Source source : JobSources.ALL) check(!source.stack().is(Items.AIR) && !source.stack().is(Items.PAPER), "no picture for " + source);
        ServerPlayer player = player(helper);
        ItemStack grinder = new ItemStack(ModItems.PALADIUM_PICKAXE.get());
        check(JobLocks.missing(player, new ItemStack(ModItems.AMETHYST_PICKAXE.get())) == null, "a beginner cannot use the amethyst pickaxe");
        check(JobLocks.missing(player, grinder) != null && JobLocks.missing(player, grinder).level() == 8, "the paladium pickaxe is free");
        Jobs.addLevels(player, Job.MINER, 7);
        check(JobLocks.missing(player, grinder) == null, "still locked at the eighth level");
        done(helper);
    }

    /** The results of a crafting table go through the guard, and still craft. */
    @GameTest(template = "empty")
    public static void craftingWorksThroughTheGuard(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        net.minecraft.world.inventory.CraftingMenu menu = new net.minecraft.world.inventory.CraftingMenu(1, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(CENTER)));
        JobLocks.guard(menu);
        menu.getSlot(1).set(new ItemStack(Items.OAK_LOG, 3));
        check(menu.getSlot(0) instanceof JobLocks.ResultGuard && menu.getSlot(0).getItem().is(Items.OAK_PLANKS), "no planks: " + menu.getSlot(0).getItem());
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        check(player.getInventory().countItem(Items.OAK_PLANKS) == 12 && menu.getSlot(1).getItem().isEmpty(), "planks " + player.getInventory().countItem(Items.OAK_PLANKS));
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
