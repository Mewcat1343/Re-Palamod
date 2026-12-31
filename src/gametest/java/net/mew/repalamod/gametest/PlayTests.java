package net.mew.repalamod.gametest;

import net.mew.repalamod.content.consumable.QuestBoost;
import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.contract.ContractItem;
import net.mew.repalamod.content.contract.Contracts;
import net.mew.repalamod.content.gadget.VolleyBallEntity;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The volley ball and the quest potion. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class PlayTests {
    /** Between walls it bounces for a while, then lies there as an item. */
    @GameTest(template = "empty", timeoutTicks = 1400, batch = "volley")
    public static void theBallBouncesThenStops(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 6, 8)) {
            if (pos.getX() == 0 || pos.getX() == 8 || pos.getZ() == 0 || pos.getZ() == 8 || pos.getY() == 1) helper.setBlock(pos, Blocks.STONE);
        }
        VolleyBallEntity ball = new VolleyBallEntity(ModEntities.VOLLEY_BALL.get(), helper.getLevel());
        Vec3 start = Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 5, 4)));
        ball.setPos(start);
        ball.setDeltaMovement(0.5, 0, 0.2);
        helper.getLevel().addFreshEntity(ball);
        boolean[] back = new boolean[1];
        helper.onEachTick(() -> back[0] |= ball.getDeltaMovement().x < -0.05);
        helper.runAfterDelay(8, () -> check(ball.isAlive(), "gone at the first wall"));
        helper.succeedWhen(() -> {
            check(!ball.isAlive(), "still flying");
            check(back[0], "it never came back");
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(4, 2, 4))).inflate(4), item -> item.getItem().is(ModItems.VOLLEY_BALL.get())).size() == 1, "no item inside the walls");
        });
    }

    @GameTest(template = "empty")
    public static void theQuestPotionCountsTwice(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "drinker"));
        ItemStack scroll = ContractItem.of(Contract.CROPS);
        player.getInventory().add(scroll);
        Contracts.count(player, Contract.CROPS);
        check(ContractItem.done(player.getInventory().getItem(0)) == 1, "one step");
        QuestBoost.give(player);
        Contracts.count(player, Contract.CROPS);
        check(ContractItem.done(player.getInventory().getItem(0)) == 3, "boosted: " + ContractItem.done(player.getInventory().getItem(0)));
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
