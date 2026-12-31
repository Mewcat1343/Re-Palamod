package net.mew.repalamod.content.corruption;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.travel.Travel;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The corrupted land, what it does to those who stay, and its monsters. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class CorruptionTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theLandCorruptsThoseWhoStay(GameTestHelper helper) {
        ServerLevel home = helper.getLevel(), land = home.getServer().getLevel(CorruptedLand.KEY);
        check(land != null, "no such land");
        BlockPos gate = helper.absolutePos(new BlockPos(4, 1, 4));
        ServerPlayer player = join(helper, "breather");
        helper.runAfterDelay(70, () -> {
            try {
                player.teleportTo(home, gate.getX() + 0.5, gate.getY(), gate.getZ() + 1.5, 0, 0);
                check(CorruptedLand.gate().travel(player, gate) && player.level() == land, "not there");
                BlockPos station = CorruptedLand.gate().station(land, gate);
                check(land.getBlockState(station).is(ModBlocks.CORRUPTED_GATE.get()), "no gate over there");
                long soil = BlockPos.betweenClosedStream(station.offset(-7, -40, -7), station.offset(7, 20, 7)).filter(pos -> land.getBlockState(pos).is(ModBlocks.CORRUPTED_SOIL.get()) || land.getBlockState(pos).is(ModBlocks.CORRUPTED_STONE.get())).count();
                check(soil > 2000, "corrupted ground: " + soil);
                check(!Travel.mayLeave(player), "a command may leave");
                Factions.of(player.server).create(player, "Corrupted");
                check(Factions.of(player.server).claim(player, new Claim(CorruptedLand.KEY, 0, 0)).message().getString().equals(Component.translatable("faction.repalamod.corrupted_land").getString()), "land claimed");

                Corruption.add(player, 50);
                Corruption.second(player);
                check(Corruption.of(player) == 48, "near the gate: " + Corruption.of(player));
                for (BlockPos pos : BlockPos.betweenClosed(station.offset(20, 40, -2), station.offset(24, 40, 2))) land.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                player.teleportTo(land, station.getX() + 22.5, station.getY() + 41, station.getZ() + 0.5, 0, 0);
                for (int i = 0; i < 100; i++) Corruption.second(player);
                check(Corruption.of(player) > 65 && Corruption.of(player) < 80, "after 100 s: " + Corruption.of(player));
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

                CorruptedZombie zombie = ModEntities.CORRUPTED_ZOMBIE.get().create(land);
                zombie.moveTo(player.position());
                land.addFreshEntity(zombie);
                zombie.hurt(player.damageSources().playerAttack(player), 1000);
                check(!zombie.isAlive() && Corruption.of(player) == 96, "after a kill: " + Corruption.of(player));

                check(CorruptedLand.gate().travel(player, station) && player.level() == home && player.blockPosition().distManhattan(gate) <= 3, "not back");
                Corruption.second(player);
                check(Corruption.of(player) == 95, "at home: " + Corruption.of(player));
            } finally {
                player.server.getPlayerList().remove(player);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20_000)
    public static void voragosComesOnlyInItsLand(GameTestHelper helper) {
        ServerLevel land = helper.getLevel().getServer().getLevel(CorruptedLand.KEY);
        BlockPos middle = helper.absolutePos(new BlockPos(4, 1, 4));
        var chunk = new net.minecraft.world.level.ChunkPos(middle);
        // a creature is only found once its land is awake
        land.setChunkForced(chunk.x, chunk.z, true);
        whenAwake(helper, land, middle.atY(200), () -> {
            try {
                for (ServerLevel level : new ServerLevel[] {helper.getLevel(), land}) callVoragos(helper, level, middle.atY(level == land ? 200 : 230), level == land ? 1 : 0);
            } finally {
                land.setChunkForced(chunk.x, chunk.z, false);
            }
            helper.succeed();
        });
    }

    /** The server of the tests runs faster than the land is made: no fixed delay is enough. */
    private static void whenAwake(GameTestHelper helper, ServerLevel level, BlockPos pos, Runnable then) {
        helper.runAfterDelay(20, () -> {
            if (level.isPositionEntityTicking(pos)) then.run();
            else whenAwake(helper, level, pos, then);
        });
    }

    private static void callVoragos(GameTestHelper helper, ServerLevel level, BlockPos floor, int expected) {
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 5, 2))) level.setBlockAndUpdate(pos, (pos.getY() == floor.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        var key = new net.minecraft.world.item.ItemStack(net.mew.repalamod.registry.ModItems.VORAGOS_KEY.get());
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        var answer = key.useOn(new net.minecraft.world.item.context.UseOnContext(level, helper.makeMockSurvivalPlayer(), net.minecraft.world.InteractionHand.MAIN_HAND, key, hit));
        var bosses = level.getEntitiesOfClass(net.mew.repalamod.content.boss.GuardianBossEntity.class, new AABB(floor).inflate(5));
        check(bosses.size() == expected, bosses.size() + " in " + level.dimension().location() + ", the key says " + answer);
        bosses.forEach(boss -> boss.discard());
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    @GameTest(template = "empty")
    public static void theRuinHoldsAChestAndASpawner(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 1, 4)).atY(240);
        CorruptedFeature.build(level, at, level.random);
        check(level.getBlockState(at).is(Blocks.SPAWNER) && level.getBlockState(at.south(2)).is(Blocks.CHEST), "inside");
        check(level.isEmptyBlock(at.north(4)) && level.isEmptyBlock(at.north(4).above()) && level.isEmptyBlock(at.north(3)), "no way in");
        check(level.getBlockEntity(at.south(2)).saveWithoutMetadata().getString("LootTable").equals(CorruptedFeature.CHEST.toString()), "no goods");
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-5, -6, -5), at.offset(5, 12, 5))) {
            level.removeBlockEntity(pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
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
