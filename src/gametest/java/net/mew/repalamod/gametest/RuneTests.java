package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.contract.ContractItem;
import net.mew.repalamod.content.contract.Contracts;
import net.mew.repalamod.content.dungeon.VaultBlock;
import net.mew.repalamod.content.rune.RuneStat;
import net.mew.repalamod.content.rune.Runes;
import net.mew.repalamod.content.spear.SpearEntity;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Runes, spears, contracts and keyring. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class RuneTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void runesAreSetFromTheInventory(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (ItemStack gear : new ItemStack[] {new ItemStack(ModItems.PALADIUM_SWORD.get()), new ItemStack(ModItems.PALADIUM_CHESTPLATE.get()), new ItemStack(ModItems.PALADIUM_PICKAXE.get())}) {
            Slot slot = new Slot(new SimpleContainer(gear), 0, 0, 0);
            ItemStack runes = new ItemStack(ModItems.LEGENDARY_RUNE.get(), 5);
            EquipmentSlot worn = RuneStat.Gear.of(gear).slot(gear);
            for (int i = 1; i <= 4; i++) {
                check(runes.overrideStackedOnOther(slot, ClickAction.SECONDARY, player), "click ignored on " + gear);
                check(Runes.of(gear).size() == Math.min(i, Runes.MAX) && runes.getCount() == 5 - Math.min(i, Runes.MAX), gear + " has " + Runes.of(gear).size());
            }
            long attributes = Runes.of(gear).stream().filter(rune -> rune.stat() != RuneStat.HASTE).count();
            long found = gear.getAttributeModifiers(worn).values().stream().filter(modifier -> modifier.getName().equals("Rune")).count();
            check(found == attributes, gear + ": " + found + " bonuses for " + attributes);
            for (Runes.Rune rune : Runes.of(gear)) check(rune.stat().gear == RuneStat.Gear.of(gear) && rune.quality() == 3, "wrong rune " + rune);
        }
        ItemStack rune = new ItemStack(ModItems.COMMON_RUNE.get());
        check(!rune.overrideStackedOnOther(new Slot(new SimpleContainer(new ItemStack(Items.DIRT)), 0, 0, 0), ClickAction.SECONDARY, player), "a rune on dirt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void spearFliesWoundsAndComesBack(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 4))));
        player.setYRot(-90);
        player.setXRot(0);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        zombie.setNoGravity(true);
        ItemStack spear = new ItemStack(ModItems.IRON_SPEAR.get());
        check(spear.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(ForgeMod.ENTITY_REACH.get()), "no reach");
        player.setItemInHand(InteractionHand.MAIN_HAND, spear);
        spear.releaseUsing(helper.getLevel(), player, spear.getUseDuration() - 5);
        check(!player.getMainHandItem().isEmpty(), "thrown without aiming");
        spear.releaseUsing(helper.getLevel(), player, spear.getUseDuration() - 20);
        check(player.getMainHandItem().isEmpty(), "still in the hand");
        helper.succeedWhen(() -> {
            check(zombie.getHealth() < zombie.getMaxHealth(), "zombie not hurt");
            var flying = helper.getLevel().getEntitiesOfClass(SpearEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(12));
            check(flying.size() == 1 && flying.get(0).spear().is(ModItems.IRON_SPEAR.get()) && flying.get(0).spear().getDamageValue() == 1, "spears " + flying.size());
            flying.get(0).discard();
            zombie.discard();
        });
    }

    @GameTest(template = "empty")
    public static void contractsCountAndPay(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack parchment = new ItemStack(ModItems.PARCHMENT.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, parchment);
        parchment.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(parchment.getCount() == 1 && player.getInventory().countItem(ModItems.SCROLL.get()) == 1, "no mission");
        player.getInventory().clearContent();

        ItemStack mission = ContractItem.of(Contract.TITANE);
        player.setItemInHand(InteractionHand.MAIN_HAND, mission);
        Contracts.count(player, ModBlocks.PALADIUM_ORE.get().defaultBlockState());
        Contracts.count(player, EntityType.ZOMBIE);
        check(ContractItem.done(mission) == 0, "counts anything");
        mission.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(!player.getMainHandItem().isEmpty(), "paid before the end");
        for (int i = 0; i < Contract.TITANE.goal + 3; i++) Contracts.count(player, ModBlocks.TITANE_ORE.get().defaultBlockState());
        check(ContractItem.done(mission) == Contract.TITANE.goal, "counted " + ContractItem.done(mission));
        mission.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(player.getInventory().countItem(ModItems.SCROLL.get()) == 0 && !player.getInventory().isEmpty(), "not paid");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keyringOpensVaults(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack ring = new ItemStack(ModItems.KEYRING.get()), keys = new ItemStack(ModItems.TITANE_KEY.get(), 3);
        check(KeyringItem.add(ring, keys) == 3 && keys.isEmpty() && KeyringItem.add(ring, new ItemStack(ModItems.TALIKUS_KEY.get())) == 1, "keys refused");
        check(KeyringItem.add(ring, new ItemStack(Items.DIAMOND)) == 0, "a diamond is no key");
        helper.setBlock(CENTER, ModBlocks.VAULT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, ring);
        BlockPos pos = helper.absolutePos(CENTER);
        helper.getBlockState(CENTER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        check(helper.getBlockState(CENTER).getValue(VaultBlock.OPEN), "vault still shut");
        check(KeyringItem.keys(ring).stream().mapToInt(ItemStack::getCount).sum() == 3, "keys left " + KeyringItem.keys(ring));
        ring.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(player.getInventory().countItem(ModItems.TITANE_KEY.get()) == 2 && player.getInventory().countItem(ModItems.TALIKUS_KEY.get()) == 1 && KeyringItem.keys(ring).isEmpty(), "keys lost");
        helper.killAllEntities();
        helper.succeed();
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "runes"));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER.north(2))));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
