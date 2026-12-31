package net.mew.repalamod.content.corruption;

import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.profile.Profiles;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The corruption event, what it does to those who stay outside, and its monsters. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class CorruptionTests {
    /** Alone in its batch: the event and the night are for the whole world. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "corruption")
    public static void theNightCorruptsThoseWhoStayOutside(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 1, 4)).atY(260);
        ServerPlayer player = join(helper, "breather");
        long time = level.getDayTime();
        helper.runAfterDelay(70, () -> {
            try {
                player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                sky(level, 18_000);
                check(level.isNight(), "no night");
                for (int i = 0; i < 100; i++) Corruption.second(player);
                check(Corruption.of(player) == 0 && !Corruption.active(level), "corrupted without the event");

                Profiles.change(player.server, Toggle.CORRUPTION, true);
                check(Corruption.active(level) && !Corruption.active(player.server.getLevel(Level.NETHER)), "the event is not there");
                for (int i = 0; i < 100; i++) Corruption.second(player);
                check(Corruption.of(player) > 20 && Corruption.of(player) < 30, "after 100 s: " + Corruption.of(player));
                float before = Corruption.of(player);
                level.setBlockAndUpdate(at.above(4), Blocks.STONE.defaultBlockState());
                Corruption.second(player);
                check(Corruption.of(player) == before - 1, "under a roof: " + Corruption.of(player));
                level.setBlockAndUpdate(at.above(4), Blocks.AIR.defaultBlockState());
                sky(level, 6000);
                Corruption.second(player);
                check(Corruption.of(player) == before - 2, "by day: " + Corruption.of(player));

                sky(level, 18_000);
                Corruption.add(player, 50);
                Corruption.protect(player, 60);
                float kept = Corruption.of(player);
                Corruption.second(player);
                check(kept < 40 && Corruption.of(player) == kept, "not immune: " + kept + ", " + Corruption.of(player));

                player.getPersistentData().remove("repalamodCorruptionImmune");
                Corruption.add(player, 100);
                float health = player.getHealth();
                player.tickCount = 60;
                Corruption.second(player);
                check(player.getHealth() == health - 2, "health: " + player.getHealth());

                CorruptedZombie zombie = ModEntities.CORRUPTED_ZOMBIE.get().create(level);
                zombie.moveTo(player.position());
                level.addFreshEntity(zombie);
                zombie.hurt(player.damageSources().playerAttack(player), 1000);
                check(!zombie.isAlive() && Corruption.of(player) == 96, "after a kill: " + Corruption.of(player));
            } finally {
                Profiles.change(player.server, Toggle.CORRUPTION, false);
                sky(level, time);
                player.server.getPlayerList().remove(player);
            }
            helper.succeed();
        });
    }

    /** Whether it is night is only worked out once per tick. */
    private static void sky(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    @GameTest(template = "empty", batch = "corruption_spawns")
    public static void partOfTheMonstersComeCorrupted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 1, 4));
        AABB around = new AABB(at).inflate(4);
        try {
            check(turned(level, at, around, MobSpawnType.NATURAL) == 0, "corrupted without the event");
            Profiles.change(level.getServer(), Toggle.CORRUPTION, true);
            int natural = turned(level, at, around, MobSpawnType.NATURAL);
            check(natural > 30 && natural < 110, "corrupted out of 200: " + natural);
            check(turned(level, at, around, MobSpawnType.SPAWNER) == 0, "a spawner was changed");
        } finally {
            Profiles.change(level.getServer(), Toggle.CORRUPTION, false);
        }
        helper.succeed();
    }

    private static int turned(ServerLevel level, BlockPos at, AABB around, MobSpawnType how) {
        int cancelled = 0;
        for (int i = 0; i < 200; i++) {
            Zombie zombie = EntityType.ZOMBIE.create(level);
            zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            ForgeEventFactory.onFinalizeSpawn(zombie, level, level.getCurrentDifficultyAt(at), how, null, null);
            if (zombie.isSpawnCancelled()) cancelled++;
        }
        var corrupted = level.getEntitiesOfClass(CorruptedZombie.class, around);
        check(corrupted.size() == cancelled, cancelled + " cancelled, " + corrupted.size() + " corrupted");
        corrupted.forEach(zombie -> zombie.discard());
        return cancelled;
    }

    @GameTest(template = "empty", batch = "corruption_voragos")
    public static void voragosComesOnlyDuringTheEvent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos floor = helper.absolutePos(new BlockPos(4, 0, 4));
        try {
            callVoragos(helper, level, floor, 0);
            Profiles.change(level.getServer(), Toggle.CORRUPTION, true);
            callVoragos(helper, level, floor, 1);
        } finally {
            Profiles.change(level.getServer(), Toggle.CORRUPTION, false);
        }
        helper.succeed();
    }

    private static void callVoragos(GameTestHelper helper, ServerLevel level, BlockPos floor, int expected) {
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        var key = new net.minecraft.world.item.ItemStack(net.mew.repalamod.registry.ModItems.VORAGOS_KEY.get());
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        var answer = key.useOn(new net.minecraft.world.item.context.UseOnContext(level, helper.makeMockSurvivalPlayer(), net.minecraft.world.InteractionHand.MAIN_HAND, key, hit));
        var bosses = level.getEntitiesOfClass(net.mew.repalamod.content.boss.GuardianBossEntity.class, new AABB(floor).inflate(5));
        check(bosses.size() == expected, bosses.size() + " guardians, the key says " + answer);
        bosses.forEach(boss -> boss.discard());
    }

    /** A big slime splits into corrupted ones, and the smallest leave slime balls. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void slimesStayCorrupted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        CorruptedSlime slime = ModEntities.CORRUPTED_SLIME.get().create(level);
        slime.setSize(4, true);
        slime.setPersistenceRequired();
        slime.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        level.addFreshEntity(slime);
        slime.kill();
        helper.runAfterDelay(30, () -> {
            var parts = level.getEntitiesOfClass(CorruptedSlime.class, new AABB(at).inflate(8), LivingEntity::isAlive);
            check(parts.size() >= 2 && parts.stream().allMatch(part -> part.getSize() == 2), "parts: " + parts.size() + ", big one: " + slime.getRemovalReason() + " " + slime.getHealth() + " " + slime.position());
            parts.forEach(part -> part.discard());
            for (int i = 0; i < 12; i++) {
                CorruptedSlime small = ModEntities.CORRUPTED_SLIME.get().create(level);
                small.setSize(1, true);
                small.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                level.addFreshEntity(small);
                small.kill();
            }
            check(level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(8)).stream().anyMatch(item -> item.getItem().is(Items.SLIME_BALL)), "no slime balls");
            helper.succeed();
        });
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
