package net.mew.repalamod.gametest;

import java.util.List;
import net.mew.repalamod.content.armor.GuardianGear;
import net.mew.repalamod.content.boss.BossKind;
import java.util.Map;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.nbt.CompoundTag;
import net.mew.repalamod.content.grinder.GrinderMetal;
import net.mew.repalamod.content.grinder.GrinderBlockEntity;
import net.mew.repalamod.content.rune.RuneItem;
import net.mew.repalamod.content.rune.Rune;
import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.contract.ContractItem;
import net.mew.repalamod.content.contract.Contracts;
import net.mew.repalamod.content.dungeon.VaultBlock;
import net.mew.repalamod.content.rune.RuneStat;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Runes, contracts and keyring. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class RuneTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void runesAreDrawnAndRaised(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (int tier = 1; tier <= Rune.TIERS; tier++) {
            for (int i = 0; i < 50; i++) {
                int found = Rune.draw(tier, helper.getLevel().random).stats().size();
                check(found == 2 || tier == 1 && found == 1, found + " statistics on tier " + tier);
            }
        }
        ItemStack fresh = new ItemStack(ModItems.EPIC_RUNE.get());
        check(Rune.of(fresh) == null, "drawn too early");
        fresh.inventoryTick(helper.getLevel(), player, 0, false);
        check(Rune.of(fresh).tier() == 3, "not drawn");

        ItemStack first = RuneItem.of(new Rune(1, Map.of(RuneStat.DAMAGE, 2, RuneStat.DODGE, 1))), second = RuneItem.of(new Rune(1, Map.of(RuneStat.DAMAGE, 1, RuneStat.CRITICAL, 2)));
        AnvilUpdateEvent anvil = new AnvilUpdateEvent(first, second, "", 0, player);
        MinecraftForge.EVENT_BUS.post(anvil);
        check(anvil.getOutput().is(ModItems.RARE_RUNE.get()) && anvil.getCost() == 10 && Rune.of(anvil.getOutput()).stats().equals(Map.of(RuneStat.DAMAGE, 3, RuneStat.DODGE, 2)), "anvil: " + Rune.of(anvil.getOutput()) + " for " + anvil.getCost());
        anvil = new AnvilUpdateEvent(first, fresh, "", 0, player);
        MinecraftForge.EVENT_BUS.post(anvil);
        check(anvil.getOutput().isEmpty() && new Rune(4, Map.of(RuneStat.DAMAGE, 9)).merge(new Rune(4, Map.of(RuneStat.DAMAGE, 9))) == null, "different tiers, or a fifth one");
        helper.succeed();
    }

    /** Only dungeon equipment, once, for the paladium of the wiki. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void grinderMergesRunes(GameTestHelper helper) {
        check(Rune.canTake(new ItemStack(ModItems.ANTIQUE_BOOTS.get())) && !Rune.canTake(new ItemStack(ModItems.ENDIUM_CHESTPLATE.get())) && !Rune.canTake(new ItemStack(ModItems.PALADIUM_SWORD.get())), "wrong equipment");
        GrinderBlockEntity grinder = new GrinderBlockEntity(helper.absolutePos(CENTER), ModBlocks.GRINDER_BLOCK.get().defaultBlockState());
        CompoundTag tag = new CompoundTag();
        tag.put("Items", grinder.items.serializeNBT());
        tag.putInt("Tank", 10);
        tag.putInt("TankType", GrinderMetal.PALADIUM.index());
        grinder.load(tag);
        for (int round = 0; round < 2; round++) {
            grinder.items.setStackInSlot(GrinderBlockEntity.TOOL, round == 0 ? new ItemStack(ModItems.ANTIQUE_CHESTPLATE.get()) : grinder.items.extractItem(GrinderBlockEntity.UPGRADE_OUT, 1, false));
            grinder.items.setStackInSlot(GrinderBlockEntity.MODIFIER, RuneItem.of(new Rune(2, Map.of(RuneStat.MAX_HEALTH, 4))));
            for (int i = 0; i < GrinderBlockEntity.UPGRADE_TICKS; i++) grinder.upgrade();
            check(grinder.data.get(0) == 2 && grinder.items.getStackInSlot(GrinderBlockEntity.UPGRADE_OUT).isEmpty() == (round == 1), "round " + round + ": " + grinder.data.get(0) + " left");
        }
        ItemStack gear = grinder.items.getStackInSlot(GrinderBlockEntity.TOOL);
        double health = gear.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.MAX_HEALTH).stream().mapToDouble(AttributeModifier::getAmount).sum();
        check(health == 4 && gear.getAttributeModifiers(EquipmentSlot.MAINHAND).isEmpty(), "health +" + health);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wornRunesProtect(GameTestHelper helper) {
        var zombie = EntityType.ZOMBIE.create(helper.getLevel());
        for (boolean dungeon : new boolean[] {true, false}) {
            FakePlayer player = player(helper);
            ItemStack helmet = new ItemStack(dungeon ? ModItems.ANTIQUE_HELMET.get() : ModItems.ENDIUM_HELMET.get());
            new Rune(4, Map.of(RuneStat.RESISTANCE, 20)).write(helmet);
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            LivingHurtEvent hurt = new LivingHurtEvent(player, helper.getLevel().damageSources().mobAttack(zombie), 10);
            MinecraftForge.EVENT_BUS.post(hurt);
            check(Math.abs(hurt.getAmount() - (dungeon ? 8 : 10)) < 0.001, helmet + ": " + hurt.getAmount());
        }
        helper.succeed();
    }

    /** The sets of the guardians: against their own guardian only, twice when whole. */
    @GameTest(template = "empty")
    public static void guardianSetsKnowTheirGuardian(GameTestHelper helper) {
        FakePlayer player = player(helper);
        var vitalys = ModEntities.BOSSES.get(BossKind.VITALYS).get().create(helper.getLevel());
        int pieces = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD)) {
            String piece = List.of("boots", "leggings", "chestplate", "helmet").get(pieces++);
            player.setItemSlot(slot, new ItemStack(GuardianGear.get(BossKind.VITALYS, GuardianGear.Tier.LEGENDARY, piece)));
            check(GuardianGear.guard(player, BossKind.VITALYS) == (pieces == 4 ? 40 : 5 * pieces) && GuardianGear.guard(player, BossKind.NIMBRIA) == 0, pieces + " pieces: " + GuardianGear.guard(player, BossKind.VITALYS));
        }
        LivingHurtEvent hurt = new LivingHurtEvent(player, helper.getLevel().damageSources().mobAttack(vitalys), 10);
        MinecraftForge.EVENT_BUS.post(hurt);
        check(Math.abs(hurt.getAmount() - 6) < 0.001, "hurt " + hurt.getAmount());
        for (BossKind own : List.of(BossKind.VITALYS, BossKind.TALIKUS)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GuardianGear.get(own, GuardianGear.Tier.PLAIN, "sword")));
            LivingHurtEvent blow = new LivingHurtEvent(vitalys, helper.getLevel().damageSources().playerAttack(player), 10);
            MinecraftForge.EVENT_BUS.post(blow);
            check(Math.abs(blow.getAmount() - (own == BossKind.VITALYS ? 11 : 10)) < 0.001, own + ": " + blow.getAmount());
        }
        check(Rune.canTake(player.getMainHandItem()), "no rune on the sword");
        helper.succeed();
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
