package net.mew.repalamod.gametest;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class BossTests {
    private static final BlockPos GROUND = new BlockPos(4, 1, 4);

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void guardiansStayInTheirDungeonAndLeaveLoot(GameTestHelper helper) {
        floor(helper);
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack key = new ItemStack(ModItems.TALIKUS_KEY.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        BlockPos ground = helper.absolutePos(GROUND);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false);
        key.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        check(bosses(helper).isEmpty() && key.getCount() == 2, "called outside of its dungeon");
        GuardianBossEntity boss = ModEntities.BOSSES.get(BossKind.TALIKUS).get().create(helper.getLevel());
        boss.moveTo(Vec3.atBottomCenterOf(ground.above()));
        boss.rise();
        helper.getLevel().addFreshEntity(boss);
        check(!boss.hurt(player.damageSources().playerAttack(player), 10), "hurt while it rises");
        helper.runAfterDelay(GuardianBossEntity.RISING_TICKS + 5, () -> {
            check(boss.getType().is(Tags.EntityTypes.BOSSES), "not a boss for the capture stone");
            check(!boss.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6)), "can be paralysed");
            float before = boss.getHealth();
            check(boss.hurt(player.damageSources().playerAttack(player), 1000) && boss.isAlive() && before - boss.getHealth() <= 40, "one blow took " + (before - boss.getHealth()));
            boss.setHealth(1);
            boss.invulnerableTime = 0;
            boss.hurt(player.damageSources().playerAttack(player), 10);
            check(boss.isDeadOrDying(), "still alive");
            List<ItemEntity> loot = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(6));
            check(loot.stream().anyMatch(item -> item.getItem().is(ModItems.COMPRESSED_PALADIUM.get())), "loot " + loot.size());
            helper.killAllEntities();
            helper.succeed();
        });
    }

    /** Nimbria runs at those who stay away, and hits what stands in its way. */
    @GameTest(template = "empty", timeoutTicks = 200, batch = "nimbria")
    public static void nimbriaCharges(GameTestHelper helper) {
        BlockPos from = helper.absolutePos(GROUND);
        for (int x = -3; x <= 16; x++) for (int z = -3; z <= 3; z++) helper.getLevel().setBlockAndUpdate(from.offset(x, 0, z), Blocks.STONE.defaultBlockState());
        GuardianBossEntity boss = ModEntities.BOSSES.get(BossKind.NIMBRIA).get().create(helper.getLevel());
        boss.moveTo(Vec3.atBottomCenterOf(from.above()));
        helper.getLevel().addFreshEntity(boss);
        LivingEntity victim = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, GROUND.offset(12, 1, 0));
        helper.onEachTick(() -> {
            boss.setTarget(victim);
            // held back, so that only the charge brings it there
            if (victim.getHealth() == victim.getMaxHealth() && helper.getTick() < 60) boss.getNavigation().stop();
        });
        helper.succeedWhen(() -> {
            check(victim.getHealth() < victim.getMaxHealth() && boss.distanceTo(victim) < 9, "not hit, " + boss.distanceTo(victim) + " blocks away");
            boss.discard();
            victim.discard();
        });
    }

    /** Both powers of each guardian, against a creature that cannot move. */
    @GameTest(template = "empty", timeoutTicks = 1400, batch = "guardians")
    public static void guardiansUseTheirPowers(GameTestHelper helper) {
        floor(helper);
        Map<BossKind, Integer> done = new java.util.EnumMap<>(BossKind.class);
        Map<BossKind, String> seen = new java.util.EnumMap<>(BossKind.class);
        int delay = 0;
        for (BossKind kind : BossKind.values()) {
            GuardianBossEntity[] boss = new GuardianBossEntity[1];
            LivingEntity[] victim = new LivingEntity[1];
            helper.runAfterDelay(delay + 1, () -> {
                boss[0] = ModEntities.BOSSES.get(kind).get().create(helper.getLevel());
                boss[0].moveTo(Vec3.atBottomCenterOf(helper.absolutePos(GROUND.offset(-2, 1, 0))));
                helper.getLevel().addFreshEntity(boss[0]);
                LivingEntity target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, GROUND.offset(2, 1, 0));
                // it must outlive the powers
                target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                target.setHealth(1000);
                victim[0] = target;
                boss[0].setHealth(boss[0].getMaxHealth() / 3);
            });
            for (int i = 2; i < 230; i++) {
                helper.runAfterDelay(delay + i, () -> {
                    // whatever its goals decide
                    boss[0].setTarget(victim[0]);
                    if (boss[0].isCasting()) done.merge(kind, 1, Integer::sum);
                    if (helper.getTick() % 40 == 0) {
                        seen.merge(kind, "%.0f hp %s at %s, golem %s at %s, sees %s, rises %.1f, head in %s; ".formatted(boss[0].getHealth(), boss[0].isRemoved() ? boss[0].getRemovalReason() : "", helper.relativePos(boss[0].blockPosition()).toShortString(),
                                victim[0].isAlive(), helper.relativePos(victim[0].blockPosition()).toShortString(), boss[0].hasLineOfSight(victim[0]), boss[0].rising(0), helper.getLevel().getBlockState(BlockPos.containing(boss[0].getEyePosition()))), String::concat);
                    }
                });
            }
            helper.runAfterDelay(delay + 235, helper::killAllEntities);
            delay += 240;
        }
        helper.runAfterDelay(delay, () -> {
            for (BossKind kind : BossKind.values()) check(done.getOrDefault(kind, 0) >= 40, kind + " cast for " + done.get(kind) + " ticks: " + seen.get(kind));
            helper.succeed();
        });
    }

    private static void floor(GameTestHelper helper) {
        // closed: water and gravel left high above by other tests come down at any time
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 8, 8)) {
            boolean wall = pos.getX() % 8 == 0 || pos.getZ() % 8 == 0 || pos.getY() == 8;
            helper.setBlock(pos, pos.getY() == 1 ? Blocks.STONE : wall ? Blocks.BARRIER : Blocks.AIR);
        }
    }

    private static List<GuardianBossEntity> bosses(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(GuardianBossEntity.class, new AABB(helper.absolutePos(GROUND)).inflate(6));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
