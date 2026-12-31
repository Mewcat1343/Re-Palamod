package net.mew.repalamod.content.mount;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class MountTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    private static FakePlayer player(GameTestHelper helper, String name) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        player.setGameMode(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(CENTER);
        player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0, 0);
        return player;
    }

    private static MountData grown(MountKind kind, int level) {
        MountData data = MountData.wild(kind);
        data.gain(MountData.step(level));
        data.tame = true;
        return data;
    }

    @GameTest(template = "empty")
    public static void wildMountIsWeakenedThenCaught(GameTestHelper helper) {
        FakePlayer hunter = player(helper, "hunter");
        MountEntity mount = helper.spawnWithNoFreeWill(ModEntities.MOUNTS.get(MountKind.TEDAROK).get(), CENTER);
        ItemStack stone = new ItemStack(ModItems.CAPTURE_STONE.get(), 2);
        mount.capture(hunter, stone);
        check(mount.isAlive() && stone.getCount() == 2, "caught with all its health");
        hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CAPTURE_SWORD.get()));
        for (int i = 0; i < 3; i++) {
            mount.invulnerableTime = 0;
            mount.hurt(helper.getLevel().damageSources().playerAttack(hunter), 500);
        }
        check(mount.isAlive() && mount.getHealth() == 1.0F, "health " + mount.getHealth());
        stone.interactLivingEntity(hunter, mount, InteractionHand.OFF_HAND);
        ItemStack gem = hunter.getInventory().items.stream().filter(stack -> stack.is(ModItems.MOUNT_GEMSTONE.get())).findFirst().orElse(ItemStack.EMPTY);
        check(mount.isRemoved() && stone.getCount() == 1 && !gem.isEmpty() && !MountGemItem.isTame(gem) && MountGemItem.read(gem).kind == MountKind.TEDAROK, "no gem");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void stableNeedsItsShapeTamesAndHeals(GameTestHelper helper) {
        BlockPos manager = helper.absolutePos(CENTER);
        var level = helper.getLevel();
        for (BlockPos at : BlockPos.betweenClosed(manager.offset(-2, -1, -2), manager.offset(2, -1, 2))) {
            boolean ring = Math.abs(at.getX() - manager.getX()) == 2 || Math.abs(at.getZ() - manager.getZ()) == 2;
            level.setBlockAndUpdate(at, ring ? ModBlocks.BARN_FOUNDATION.get().defaultBlockState() : Blocks.HAY_BLOCK.defaultBlockState());
            if (ring) level.setBlockAndUpdate(at.above(), ModBlocks.BARN_FENCE.get().defaultBlockState());
        }
        level.setBlockAndUpdate(manager, ModBlocks.BARN_MANAGER.get().defaultBlockState());
        BarnBlock.Plan plan = BarnBlock.plan(level, manager);
        check(plan.problem().isEmpty() && plan.side() == 3 && BarnBlock.room(3) == 4, plan.toString());
        level.removeBlock(manager.offset(2, 0, 2), false);
        check(BarnBlock.plan(level, manager).problem().equals("fences"), BarnBlock.plan(level, manager).toString());
        level.setBlockAndUpdate(manager.offset(2, 0, 2), ModBlocks.BARN_FENCE.get().defaultBlockState());
        level.removeBlock(manager.offset(1, -1, 0), false);
        check(BarnBlock.plan(level, manager).problem().equals("square"), BarnBlock.plan(level, manager).toString());
        level.setBlockAndUpdate(manager.offset(1, -1, 0), Blocks.HAY_BLOCK.defaultBlockState());

        FakePlayer owner = player(helper, "groom");
        BarnBlock.Entity stable = (BarnBlock.Entity) level.getBlockEntity(manager);
        stable.fit(plan);
        MountData data = grown(MountKind.DANCAROK, 10);
        data.tame = false;
        data.health = 0;
        data.wounded = true;
        ItemStack gem = ((MountGemItem) ModItems.MOUNT_GEMSTONE.get()).of(data);
        check(stable.add(owner, gem) && gem.isEmpty() && stable.mounts().get(0).tame, "not tamed");
        String id = data.id.toString();
        owner.getInventory().add(new ItemStack(ModItems.BANDAGE.get(), 3));
        for (int i = 0; i < 3; i++) stable.answer(owner, new Mounts.Ask(Mounts.Action.STABLE_HEAL, id, 0, manager));
        check(stable.mounts().get(0).care == 0, "healed without an incubator");
        level.setBlockAndUpdate(manager.offset(1, 0, 1), ModBlocks.BARN_INCUBATOR.get().defaultBlockState());
        for (int i = 0; i < 4; i++) stable.answer(owner, new Mounts.Ask(Mounts.Action.STABLE_HEAL, id, 0, manager));
        check(stable.mounts().get(0).care == 3 * MountData.CARE_TICKS && owner.getInventory().countItem(ModItems.BANDAGE.get()) == 0, "care " + stable.mounts().get(0).care);
        stable.answer(owner, new Mounts.Ask(Mounts.Action.STABLE_EQUIP, id, 0, manager));
        check(Mounts.mount(owner) == null, "equipped while healed");
        for (int i = 0; i < 3 * MountData.CARE_TICKS / 20; i++) stable.heal(20);
        MountData healed = stable.mounts().get(0);
        check(Math.abs(healed.health - 12) < 0.1F && !healed.wounded, "health " + healed.health);
        stable.answer(owner, new Mounts.Ask(Mounts.Action.STABLE_EQUIP, id, 0, manager));
        check(stable.mounts().isEmpty() && Mounts.mount(owner) != null, "not equipped");
        stable.answer(owner, new Mounts.Ask(Mounts.Action.STABLE_STORE, "", 0, manager));
        check(stable.mounts().size() == 1 && Mounts.mount(owner) == null, "not put back");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void mountIsCalledLearnsAndFalls(GameTestHelper helper) {
        FakePlayer owner = player(helper, "caller");
        check(Mounts.equip(owner, grown(MountKind.DANCAROK, 20)) && !Mounts.equip(owner, grown(MountKind.RAVIROK, 20)), "two mounts");
        check(Mounts.summon(owner), "not called");
        MountEntity mount = Mounts.out(owner);
        check(mount.isOwner(owner) && mount.getMaxHealth() == 80 && !mount.shouldBeSaved(), "health " + mount.getMaxHealth());
        check(!mount.hurt(helper.getLevel().damageSources().playerAttack(owner), 5), "hurt by its owner");
        PlayerXpEvent.XpChange gain = new PlayerXpEvent.XpChange(owner, 101);
        int before = Mounts.mount(owner).xp;
        Mounts.onExperience(gain);
        check(gain.getAmount() == 51 && Mounts.mount(owner).xp == before + 50, "shared " + gain.getAmount());
        Mounts.items(owner).setItem(0, new ItemStack(Items.DIAMOND, 7));
        Mounts.items(owner).setItem(Mounts.HORN, new ItemStack(ModItems.TITANE_HORN.get()));
        check(mount.horn().equals("titane"), "horn " + mount.horn());
        mount.die(helper.getLevel().damageSources().generic());
        // the owner is looked for among the connected players: a test has none
        check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(4)).isEmpty(), "bags of a stranger");
        Mounts.dismiss(owner);
        check(Mounts.out(owner) == null, "still there");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void dancarokDigsOnlyWithItsHorn(GameTestHelper helper) {
        FakePlayer rider = player(helper, "digger");
        for (BlockPos at : BlockPos.betweenClosed(new BlockPos(1, 2, 7), new BlockPos(7, 6, 7))) helper.setBlock(at, Blocks.STONE);
        Mounts.equip(rider, grown(MountKind.DANCAROK, 20));
        check(Mounts.summon(rider), "not called");
        MountEntity mount = Mounts.out(rider);
        BlockPos at = helper.absolutePos(CENTER);
        mount.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 1.2D, 0, 0);
        rider.startRiding(mount, true);
        for (int i = 0; i < 3; i++) dig(mount, 1);
        check(!mount.isDigging(), "digs without a horn");
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 2, 7));
        Mounts.items(rider).setItem(Mounts.HORN, new ItemStack(ModItems.AMETHYST_HORN.get()));
        dig(mount, 40);
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 2, 7), new BlockPos(7, 6, 7))) if (helper.getBlockState(pos).isAir()) broken++;
        check(broken == 9, broken + " blocks");
        check(Mounts.horn(rider).getDamageValue() == 1, "wear " + Mounts.horn(rider).getDamageValue());
        rider.stopRiding();
        Mounts.dismiss(rider);
        done(helper);
    }

    private static void dig(MountEntity mount, int ticks) {
        mount.digs(true);
        for (int i = 0; i < ticks && mount.isDigging(); i++) mount.tick();
    }

    @GameTest(template = "empty")
    public static void elephantTakesSevenHeartsThroughPaladium(GameTestHelper helper) {
        ElephantEntity elephant = helper.spawnWithNoFreeWill(ModEntities.ELEPHANT.get(), CENTER);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.PALADIUM_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.PALADIUM_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.PALADIUM_LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.PALADIUM_BOOTS.get()));
        for (EquipmentSlot slot : EquipmentSlot.values()) player.getAttributes().addTransientAttributeModifiers(player.getItemBySlot(slot).getAttributeModifiers(slot));
        // the game halves the blows in easy worlds
        var server = helper.getLevel().getServer();
        var before = helper.getLevel().getDifficulty();
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        elephant.doHurtTarget(player);
        server.setDifficulty(before, true);
        float taken = player.getMaxHealth() - player.getHealth();
        check(Math.abs(taken - 14) < 0.6F, "took " + taken + " of " + ElephantEntity.DAMAGE + ", armour " + player.getArmorValue());
        done(helper);
    }

    private static void done(GameTestHelper helper) {
        helper.killAllEntities();
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
