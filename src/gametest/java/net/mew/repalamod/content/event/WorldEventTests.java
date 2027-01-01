package net.mew.repalamod.content.event;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** The five events, from the warning to the winner. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class WorldEventTests {
    @GameTest(template = "empty", batch = "events")
    public static void theFirstRightAnswerIsPaid(GameTestHelper helper) {
        ServerPlayer player = join(helper, "scholar");
        try {
            check(!Quiz.answer(player, "10"), "no question yet");
            Quiz.ask(player.server);
            String right = Quiz.solution();
            check(!right.isEmpty() && !Quiz.answer(player, "xyz") && Quiz.answer(player, " " + right.toUpperCase(java.util.Locale.ROOT) + " !"), "refused: " + right);
            check(!Quiz.answer(player, right), "paid twice");
        } finally {
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "events", timeoutTicks = 200)
    public static void everyEventIsWon(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WorldEvents events = WorldEvents.of(level.getServer());
        BlockPos test = helper.absolutePos(new BlockPos(4, 1, 4)), floor = new BlockPos((test.getX() & ~15) + 8, 280, (test.getZ() & ~15) + 8);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-10, -7, -10), floor.offset(10, 0, 10))) level.setBlock(pos, (pos.getY() == floor.getY() ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState(), 2);
        ServerPlayer player = join(helper, "hero");
        try {
            check(WorldEvents.suits(level, floor.getX(), floor.getZ()), "natural ground refused");
            level.setBlock(floor.offset(4, 1, 4), Blocks.OAK_PLANKS.defaultBlockState(), 2);
            check(!WorldEvents.suits(level, floor.getX(), floor.getZ()), "a house accepted");
            level.setBlock(floor.offset(4, 1, 4), Blocks.AIR.defaultBlockState(), 2);

            for (EventKind kind : List.of(EventKind.SUPPLY, EventKind.HILL, EventKind.TOTEM, EventKind.EGG, EventKind.METEOR)) {
                player.teleportTo(level, floor.getX() + 3.5, 281, floor.getZ() + 0.5, 0, 0);
                events.announce(level, kind, floor.above(), 0);
                check(!events.started() && events.kind() == kind, "announced");
                events.begin(level);
                BlockPos at = events.pos();
                check(events.started() && level.getBlockState(at).is(ModBlocks.EVENT_BLOCK.get()) && level.getBlockState(at).getValue(EventBlock.KIND) == kind, kind + " did not begin at " + at + ": " + level.getBlockState(at) + " " + level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floor.getX(), floor.getZ()));
                EventEntity place = (EventEntity) level.getBlockEntity(at);
                CompoundTag saved = place.saveWithoutMetadata();
                place.load(saved);
                switch (kind) {
                    case SUPPLY -> {
                        place.second(level);
                        check(place.guards() >= 4, "guards: " + place.guards());
                        place.touch(player);
                        check(events.kind() == kind, "opened under guard");
                        level.getEntitiesOfClass(Mob.class, new AABB(at).inflate(20)).forEach(LivingEntity::kill);
                        place.touch(player);
                    }
                    case HILL -> {
                        for (int i = 0; i < EventEntity.HOLD; i++) {
                            check(events.kind() == kind, "won too early, at " + i);
                            place.second(level);
                        }
                    }
                    case TOTEM -> {
                        place.strike(player);
                        place.strike(player);
                        check(place.progress() == 1, "two blows at once");
                        CompoundTag tag = place.saveWithoutMetadata();
                        tag.putInt("Progress", EventEntity.BLOWS - 1);
                        EventEntity fresh = new EventEntity(at, level.getBlockState(at));
                        fresh.load(tag);
                        level.setBlockEntity(fresh);
                        fresh.strike(player);
                    }
                    case EGG -> {
                        place.touch(player);
                        check(level.getBlockState(at).getValue(EventBlock.TAKEN), "still on its pedestal");
                        for (int i = 0; i < 30; i++) place.second(level);
                        check(place.progress() == 30, "kept for " + place.progress());
                        player.teleportTo(level, at.getX() + EventEntity.LEASH + 4, 281, at.getZ(), 0, 0);
                        place.second(level);
                        check(place.progress() == 0 && !level.getBlockState(at).getValue(EventBlock.TAKEN), "it went away with its holder");
                        // beaten by another player, who takes it
                        ServerPlayer thief = join(helper, "thief");
                        try {
                            for (ServerPlayer each : List.of(player, thief)) each.teleportTo(level, at.getX() + 3.5, 281, at.getZ() + 0.5, 0, 0);
                            place.touch(thief);
                            place.touch(player);
                            for (int i = 0; i < 5; i++) place.second(level);
                            check(place.progress() == 5, "taken from a living holder");
                            place.fell(level, thief, player);
                            check(place.progress() == 0, "the count goes on");
                        } finally {
                            thief.server.getPlayerList().remove(thief);
                        }
                        place.load(place.saveWithoutMetadata());
                        for (int i = 0; i < EventEntity.HOLD; i++) {
                            check(events.kind() == kind, "won too early, at " + i);
                            place.second(level);
                        }
                    }
                    case METEOR -> {
                        long ores = BlockPos.betweenClosedStream(at.offset(-3, -3, -3), at.offset(3, 3, 3)).filter(pos -> level.getBlockState(pos).is(ModBlocks.AMETHYST_ORE.get()) || level.getBlockState(pos).is(ModBlocks.TITANE_ORE.get()) || level.getBlockState(pos).is(ModBlocks.PALADIUM_ORE.get())).count();
                        check(ores >= 4, "ores: " + ores);
                        place.touch(player);
                    }
                }
                check(events.kind() == null && level.isEmptyBlock(at), kind + " is not over");
                List<ItemEntity> goods = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(4));
                check(goods.size() >= 4, kind + " gave " + goods.size());
                goods.forEach(Entity::discard);
            }

            // a stopped event leaves nothing behind
            events.announce(level, EventKind.HILL, floor.above(), 0);
            check(WorldEvents.load(events.save(new CompoundTag())).kind() == EventKind.HILL, "not saved");
            events.over(level, events.pos(), EventKind.HILL, null);
            check(events.kind() == null, "not stopped");
        } finally {
            player.server.getPlayerList().remove(player);
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-10, -7, -10), floor.offset(10, 6, 10))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            level.getEntitiesOfClass(Entity.class, new AABB(floor).inflate(24), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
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
