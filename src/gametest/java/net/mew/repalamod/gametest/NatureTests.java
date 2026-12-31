package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.block.XpOreBlock;
import net.mew.repalamod.content.ring.RingRepair;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

/** What is mined, cut and worn: the ores, the trees and the rings. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class NatureTests {
    private static final String EMPTY = "empty";
    private static final BlockPos CENTER = new BlockPos(4, 4, 4);

    @GameTest(template = EMPTY)
    public static void xpOreIsMinedThreeTimes(GameTestHelper helper) {
        ServerPlayer player = player(helper, "xp_ore");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_PICKAXE.get()));
        helper.setBlock(CENTER, ModBlocks.XP_ORE.get());
        for (int stage = 0; stage < 3; stage++) {
            check(helper.getBlockState(CENTER).is(ModBlocks.XP_ORE.get()) && helper.getBlockState(CENTER).getValue(XpOreBlock.STAGE) == stage, "stage " + stage + " expected, not " + helper.getBlockState(CENTER));
            check(player.experienceLevel == stage, "level " + player.experienceLevel + " at stage " + stage);
            helper.assertItemEntityNotPresent(net.minecraft.world.item.Items.COBBLESTONE, CENTER, 2);
            player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        }
        check(player.experienceLevel == 3, "three levels expected, not " + player.experienceLevel);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(net.minecraft.world.item.Items.COBBLESTONE, CENTER, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void ringGivesItsDurabilityToItsMetal(GameTestHelper helper) {
        ServerPlayer player = player(helper, "ring");
        ItemStack ring = new ItemStack(ModItems.PALADIUM_BIG_RING.get()), helmet = damaged(new ItemStack(ModItems.PALADIUM_HELMET.get())), sword = damaged(new ItemStack(ModItems.PALADIUM_SWORD.get())), other = damaged(new ItemStack(ModItems.TITANE_SWORD.get()));
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        player.setItemSlot(EquipmentSlot.OFFHAND, other);
        for (int i = 0; i < 100; i++) RingRepair.mend(player, ring);
        check(!helmet.isDamaged(), "the helmet is not repaired");
        check(!sword.isDamaged(), "the sword in the hand is not repaired");
        check(other.getDamageValue() == 40, "a paladium ring repaired titane");
        check(ring.getDamageValue() == 80, "the ring gave 80 points but lost " + ring.getDamageValue());
        helper.succeed();
    }

    /** Without its slots, the button of Curios stays dead. */
    @GameTest(template = EMPTY)
    public static void playerHasThreeRingSlots(GameTestHelper helper) {
        ServerPlayer player = player(helper, "slots");
        var slots = CuriosApi.getPlayerSlots(player);
        check(slots.containsKey("ring") && slots.get("ring").getSize() == 3, "slots of the player: " + slots.keySet());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void palaAppleHelpsLikeAGoldenOne(GameTestHelper helper) {
        ServerPlayer player = player(helper, "apple");
        new ItemStack(ModItems.PALA_APPLE.get()).finishUsingItem(helper.getLevel(), player);
        check(player.hasEffect(MobEffects.REGENERATION) && player.hasEffect(MobEffects.MOVEMENT_SPEED) && player.hasEffect(MobEffects.ABSORPTION), "effects: " + player.getActiveEffectsMap().keySet());
        helper.succeed();
    }

    private static ItemStack damaged(ItemStack stack) {
        stack.setDamageValue(40);
        return stack;
    }

    static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(("nature" + name).getBytes()), "nature"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.removeAllEffects();
        player.setExperienceLevels(0);
        player.moveTo(helper.absoluteVec(CENTER.getCenter().add(0, 1, 0)));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
