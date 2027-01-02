package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.armor.ArmorEffects;
import net.mew.repalamod.content.armor.JetpackItem;
import net.mew.repalamod.content.armor.Jetpacks;
import net.mew.repalamod.content.armor.LegendaryArmors;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.UUID;

/** Jetpack, single pieces with a power and powers of the sets. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class LegendaryArmorTests {
    @GameTest(template = "empty")
    public static void amuletsMergeOnlyInThePaladiumAnvil(GameTestHelper helper) {
        var player = helper.makeMockSurvivalPlayer();
        player.experienceLevel = 30;
        var at = helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 4));
        for (var anvil : java.util.List.of(net.mew.repalamod.registry.ModBlocks.TITANE_ANVIL, net.mew.repalamod.registry.ModBlocks.PALADIUM_ANVIL)) {
            helper.getLevel().setBlockAndUpdate(at, anvil.get().defaultBlockState());
            var menu = (net.minecraft.world.inventory.AnvilMenu) helper.getLevel().getBlockState(at).getMenuProvider(helper.getLevel(), at).createMenu(1, player.getInventory(), player);
            menu.getSlot(0).set(new ItemStack(ModItems.ENDIUM_CHESTPLATE.get()));
            menu.getSlot(1).set(new ItemStack(ModItems.COMBAT_AMULET.get(), 1));
            ItemStack merged = menu.getSlot(2).getItem().copy();
            boolean right = anvil == net.mew.repalamod.registry.ModBlocks.PALADIUM_ANVIL;
            check(merged.isEmpty() != right, anvil.getId() + " gives " + merged);
            if (!right) continue;
            check(menu.getCost() == net.mew.repalamod.content.amulet.AmuletFusion.COST && menu.getSlot(2).mayPickup(player), "cost " + menu.getCost());
            menu.getSlot(2).onTake(player, merged);
            check(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty() && player.experienceLevel == 15, "not paid: " + player.experienceLevel);
            check(net.mew.repalamod.content.amulet.AmuletFusion.of(merged) == ModItems.COMBAT_AMULET.get(), "no amulet inside");
            check(net.mew.repalamod.content.amulet.AmuletFusion.merge(merged, new ItemStack(ModItems.MAGMA_AMULET.get())).isEmpty(), "two amulets in one piece");
            check(net.mew.repalamod.content.amulet.AmuletFusion.merge(new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE), new ItemStack(ModItems.MAGMA_AMULET.get())).isEmpty(), "diamond takes one");
            player.setItemSlot(EquipmentSlot.CHEST, merged);
            player.tickCount = 20;
            net.mew.repalamod.content.amulet.AmuletFusion.onTick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END, player));
            check(player.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "no effect once worn");
        }
        helper.succeed();
    }

    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @GameTest(template = "empty")
    public static void jetpackBurnsItsFuel(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack pack = new ItemStack(ModItems.JETPACK.get()), coal = new ItemStack(Items.COAL, 64), lava = new ItemStack(Items.LAVA_BUCKET);
        check(!JetpackItem.refuel(pack, lava) && !JetpackItem.refuel(pack, new ItemStack(Items.DIAMOND)), "wrong fuel taken");
        check(JetpackItem.refuel(pack, coal) && JetpackItem.fuel(pack) == JetpackItem.TANK && coal.getCount() == 34, "coal left " + coal.getCount());
        check(!JetpackItem.refuel(pack, coal), "a full tank takes more");
        player.setItemSlot(EquipmentSlot.CHEST, pack);
        Jetpacks.start(player);
        player.fallDistance = 30.0F;
        for (int i = 0; i < 10; i++) Jetpacks.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        check(JetpackItem.fuel(pack) == JetpackItem.TANK - 10 && player.fallDistance == 0 && player.getAbilities().mayfly, "fuel " + JetpackItem.fuel(pack));
        JetpackItem.setFuel(pack, 0);
        Jetpacks.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        check(!player.getAbilities().mayfly && !Jetpacks.canFly(player), "still flies when empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void singlePiecesHaveTheirPower(GameTestHelper helper) {
        FakePlayer player = player(helper);
        check(ModItems.TRAVEL_BOOTS.get().getDefaultInstance().getAttributeModifiers(EquipmentSlot.FEET).containsKey(ForgeMod.STEP_HEIGHT_ADDITION.get()), "no step");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SCUBA_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.JUMP_CHEST.get()));
        player.tickCount = 20;
        ArmorEffects.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        check(player.hasEffect(MobEffects.WATER_BREATHING) && player.hasEffect(MobEffects.JUMP), "no effect");
        check(fall(player) == 0.5F, "jump chest: " + fall(player));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SLIMY_HELMET.get()));
        check(fall(player) == 0.0F, "slime: " + fall(player));
        ArmorEffects.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        check(!player.hasEffect(MobEffects.WATER_BREATHING), "breath kept");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void setsMakePeace(GameTestHelper helper) {
        FakePlayer blue = player(helper), other = player(helper);
        List<RegistryObject<Item>> team = List.of(ModItems.TOURNAMENT_BLUE_HELMET, ModItems.TOURNAMENT_BLUE_CHESTPLATE, ModItems.TOURNAMENT_BLUE_LEGGINGS, ModItems.TOURNAMENT_BLUE_BOOTS);
        dress(blue, team);
        check(!truce(blue, other), "peace with everyone");
        dress(other, team);
        check(truce(blue, other), "team mates wound each other");
        dress(other, List.of(ModItems.TOURNAMENT_RED_HELMET, ModItems.TOURNAMENT_RED_CHESTPLATE, ModItems.TOURNAMENT_RED_LEGGINGS, ModItems.TOURNAMENT_RED_BOOTS));
        check(!truce(blue, other), "peace with the other team");

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.setTarget(other);
        check(zombie.getTarget() == other, "no target");
        zombie.setTarget(null);
        dress(other, List.of(ModItems.INVOKER_HELMET, ModItems.INVOKER_CHESTPLATE, ModItems.INVOKER_LEGGINGS, ModItems.INVOKER_BOOTS));
        zombie.setTarget(other);
        check(zombie.getTarget() == null, "the undead attack the invoker");
        zombie.setLastHurtByMob(other);
        zombie.setTarget(other);
        check(zombie.getTarget() == other, "the undead forgive everything");
        zombie.discard();
        helper.succeed();
    }

    private static void dress(FakePlayer player, List<RegistryObject<Item>> set) {
        for (int i = 0; i < 4; i++) player.setItemSlot(SLOTS[i], new ItemStack(set.get(i).get()));
    }

    private static boolean truce(FakePlayer victim, FakePlayer attacker) {
        LivingAttackEvent event = new LivingAttackEvent(victim, victim.damageSources().playerAttack(attacker), 5.0F);
        LegendaryArmors.onAttack(event);
        return event.isCanceled();
    }

    private static float fall(FakePlayer player) {
        LivingFallEvent event = new LivingFallEvent(player, 20.0F, 1.0F);
        LegendaryArmors.onFall(event);
        return event.getDamageMultiplier();
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "armor"));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER.north(2))));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
