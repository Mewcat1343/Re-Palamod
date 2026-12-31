package net.mew.repalamod.content.outpost;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The conquest of an outpost, second by second, and the anvils. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class OutpostTests {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    @GameTest(template = "empty")
    public static void anOutpostIsConqueredThenTaken(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos test = helper.absolutePos(CENTER), floor = new BlockPos((test.getX() & ~15) + 8, 285, (test.getZ() & ~15) + 8);
        OutpostFeature.build(level, RandomSource.create(4), floor);
        BlockPos at = floor.above(2);
        check(level.getBlockEntity(at) instanceof OutpostTotemEntity, "no totem");
        OutpostTotemEntity totem = (OutpostTotemEntity) level.getBlockEntity(at);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int step = 2; step <= OutpostFeature.HALF; step++) check(level.isEmptyBlock(floor.above().relative(side, step)) && level.isEmptyBlock(floor.above(2).relative(side, step)), "way blocked to the " + side + " at " + step);
        }
        ServerPlayer first = join(helper, "first"), second = join(helper, "second");
        try {
            Vec3 near = Vec3.atBottomCenterOf(floor.offset(3, 1, 3)), far = Vec3.atBottomCenterOf(floor.offset(0, 1, 60));
            first.teleportTo(level, near.x, near.y, near.z, 0, 0);
            second.teleportTo(level, far.x, far.y, far.z, 0, 0);
            for (int i = 0; i < 40; i++) totem.second(level);
            check(totem.progress() == 40, "after 40 s: " + totem.progress());
            check(!totem.guards().isEmpty(), "no guards");

            second.teleportTo(level, near.x, near.y, near.z, 0, 0);
            for (int i = 0; i < 10; i++) totem.second(level);
            check(totem.progress() == 40, "it moves while disputed: " + totem.progress());
            second.teleportTo(level, far.x, far.y, far.z, 0, 0);

            // stepping in and out around the second wave does not call it again
            for (int i = 0; i < 20; i++) {
                first.teleportTo(level, far.x, far.y, far.z, 0, 0);
                for (int j = 0; j < 7; j++) totem.second(level);
                first.teleportTo(level, near.x, near.y, near.z, 0, 0);
                for (int j = 0; j < 14; j++) totem.second(level);
            }
            check(totem.guards().size() <= 7, "guards without end: " + totem.guards().size());

            for (int i = 0; i < 80; i++) totem.second(level);
            check(totem.ownerName().isEmpty() && totem.progress() == OutpostTotemEntity.CONQUEST - 1, "taken with guards alive: " + totem.progress());
            for (UUID id : totem.guards()) if (level.getEntity(id) instanceof LivingEntity guard) guard.kill();
            for (int i = 0; i < 3; i++) totem.second(level);
            check(totem.ownerName().equals("first"), "owner: " + totem.ownerName());
            check(level.getBlockState(at).getValue(OutpostTotemBlock.HELD), "not lit");
            check(first.getAdvancements().getOrStartProgress(level.getServer().getAdvancements().getAdvancement(net.mew.repalamod.RepalamodMod.id("outpost"))).isDone(), "no advancement");

            check(totem.goods() == 1, "goods: " + totem.goods());
            totem.talk(second);
            check(totem.goods() == 1, "given to a stranger");
            totem.talk(first);
            check(totem.goods() == 0 && !level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(6)).isEmpty(), "nothing given");

            // a day later there is no more than three loads, and the place can change hands
            CompoundTag tag = totem.saveWithoutMetadata();
            long day = 100_000;
            tag.putLong("PeaceUntil", tag.getLong("PeaceUntil") - day);
            tag.putLong("NextGoods", tag.getLong("NextGoods") - day);
            totem.load(tag);
            totem.second(level);
            check(totem.goods() == OutpostTotemEntity.MAX_GOODS, "after a day: " + totem.goods());
            first.teleportTo(level, far.x, far.y, far.z, 0, 0);
            second.teleportTo(level, near.x, near.y, near.z, 0, 0);
            for (int i = 0; i < 100; i++) {
                totem.second(level);
                for (UUID id : totem.guards()) if (level.getEntity(id) instanceof LivingEntity guard) guard.kill();
            }
            check(totem.ownerName().equals("second"), "not taken: " + totem.ownerName());

            var dig = new BlockEvent.BreakEvent(level, floor.offset(5, 0, 0), level.getBlockState(floor), second);
            check(MinecraftForge.EVENT_BUS.post(dig), "dug in an outpost");
        } finally {
            for (ServerPlayer player : new ServerPlayer[] {first, second}) player.server.getPlayerList().remove(player);
            for (UUID id : totem.guards()) if (level.getEntity(id) != null) level.getEntity(id).discard();
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-13, -8, -13), floor.offset(13, 11, 13))) {
                if (level.getBlockState(pos).hasBlockEntity()) level.removeBlockEntity(pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        check(!OutpostTotemEntity.near(level, floor, 12), "the totem is still remembered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void metalAnvilsForgetFormerRepairs(GameTestHelper helper) {
        ServerPlayer player = join(helper, "smith");
        try {
            BlockPos at = helper.absolutePos(CENTER);
            int[] costs = new int[2];
            for (int i = 0; i < 2; i++) {
                var block = i == 0 ? Blocks.ANVIL : ModBlocks.PALADIUM_ANVIL.get();
                helper.setBlock(CENTER, block);
                player.teleportTo(helper.getLevel(), at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
                AbstractContainerMenu menu = block.defaultBlockState().getMenuProvider(helper.getLevel(), at).createMenu(1, player.getInventory(), player);
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                sword.setDamageValue(800);
                sword.setRepairCost(31);
                menu.getSlot(0).set(sword);
                menu.getSlot(1).set(new ItemStack(Items.DIAMOND, 1));
                costs[i] = ((net.minecraft.world.inventory.AnvilMenu) menu).getCost();
                check(menu.getSlot(0).getItem().getBaseRepairCost() == 31, "the sword changed: " + menu.getSlot(0).getItem().getBaseRepairCost());
                check(menu.stillValid(player), "closed at once");
                if (i == 1) {
                    ItemStack result = menu.getSlot(2).getItem();
                    check(result.getBaseRepairCost() == 15, "cost written: " + result.getBaseRepairCost());
                    player.giveExperienceLevels(50);
                    menu.quickMoveStack(player, 2);
                    check(player.getInventory().contains(new ItemStack(Items.DIAMOND_SWORD)) || player.getInventory().hasAnyMatching(stack -> stack.is(Items.DIAMOND_SWORD)), "not taken");
                    helper.assertBlockPresent(ModBlocks.PALADIUM_ANVIL.get(), CENTER);
                }
            }
            check(costs[0] == 32 && costs[1] == 8, "prices: " + costs[0] + ", " + costs[1]);
        } finally {
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static ServerPlayer join(GameTestHelper helper, String name) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), name)) {
            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.server.getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
