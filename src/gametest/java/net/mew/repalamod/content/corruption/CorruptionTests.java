package net.mew.repalamod.content.corruption;

import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.registry.ModBlocks;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The corrupted land, what it does to those who walk there, and its monsters. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class CorruptionTests {
    /** Alone in its batch: the event is for the whole world. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "corruption")
    public static void theLandSpreadsHurtsAndHeals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos foot = helper.absolutePos(new BlockPos(4, 1, 4));
        // the land is the surface, whatever hangs above the tests
        BlockPos at = foot.atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, foot.getX(), foot.getZ()) + 4);
        ServerPlayer player = join(helper, "walker");
        CorruptedZones zones = CorruptedZones.of(level);
        helper.runAfterDelay(70, () -> {
            try {
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setBlockAndUpdate(at.offset(x, 0, z), (x == 1 ? Blocks.BRICKS : Blocks.GRASS_BLOCK).defaultBlockState());
                BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
                level.setBlockAndUpdate(at.offset(-1, 1, 0), stairs);
                level.setBlockAndUpdate(at.offset(0, 1, 1), Blocks.DANDELION.defaultBlockState());
                level.setBlockAndUpdate(at.offset(0, 1, -1), Blocks.CHEST.defaultBlockState());
                player.teleportTo(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
                player.tickCount = 40;
                float health = player.getHealth();
                Corruption.second(player);
                check(player.getHealth() == health && !Corruption.active(level), "hurt without the event");

                Profiles.change(player.server, Toggle.CORRUPTION, true);
                zones.start(at);
                zones.start(at.east());
                check(zones.zones().size() == 1, zones.zones().size() + " lands");
                for (int i = 0; i < 160; i++) zones.tick(level);
                check(zones.zones().get(0).radius() >= 5, "radius " + zones.zones().get(0).radius());
                check(level.getBlockState(at).is(ModBlocks.CORRUPTED_BLOCK.get()) && level.getBlockState(at).getValue(CorruptedBlock.ORIGIN) == CorruptedBlock.Origin.GRASS, "ground " + level.getBlockState(at) + " under " + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) + " at " + at + " inside " + zones.inside(at.getX() + 0.5, at.getZ() + 0.5) + " " + level.getBlockState(at.atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - 1)));
                for (BlockPos taken : new BlockPos[] {at.east(), at.offset(-1, 1, 0), at.offset(-1, 0, 1)}) check(level.getBlockState(taken).is(ModBlocks.CORRUPTED_BLOCK.get()), "not taken: " + level.getBlockState(taken));
                check(level.getBlockState(at.offset(0, 1, 1)).isAir() && level.getBlockState(at.offset(0, 1, -1)).is(Blocks.CHEST), "flower or chest");
                // as if the world were closed and opened again
                CorruptedMemory memory = CorruptedMemory.of(level.getChunkAt(at));
                memory.deserializeNBT(memory.serializeNBT());
                for (int i = 0; i < 40; i++) zones.paint(level);
                check(level.getBiome(at.above()).is(Corruption.BIOME) && !level.getBiome(at.above().east(60)).is(Corruption.BIOME), "biome " + level.getBiome(at));

                Corruption.second(player);
                check(player.getHealth() == health - 2 && Corruption.of(player) == 10, "health " + player.getHealth() + ", " + Corruption.of(player));
                player.invulnerableTime = 0;
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SYMBIOTIC_ARMOR_HELMET.get()));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SYMBIOTIC_ARMOR_CHESTPLATE.get()));
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SYMBIOTIC_ARMOR_LEGGINGS.get()));
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SYMBIOTIC_ARMOR_BOOTS.get()));
                Corruption.second(player);
                check(player.getHealth() == health - 2, "hurt in symbiotic armour: " + player.getHealth());

                player.kill();
                check(Corruption.stained(player), "no stains");
                check(Corruption.clean(player) && !Corruption.stained(player) && !Corruption.clean(player), "the stains stay");

                CorruptedZones.Zone zone = zones.zones().get(0);
                zone.purify(40);
                check(zone.fight() == 1, "a little pushes it back");
                zone.purify(CorruptedZones.PUSH);
                check(zone.fight() == 2, "much does not push it back");
                for (int i = 0; i < 600 && !zones.zones().isEmpty(); i++) zones.tick(level);
                for (int i = 0; i < 200; i++) zones.tick(level);
                for (int i = 0; i < 40; i++) zones.paint(level);
                check(!Corruption.active(level), "beaten, but the event goes on");
                check(!level.getBiome(at.above()).is(Corruption.BIOME), "the biome stays");
                check(level.getBlockState(at.east()).is(Blocks.BRICKS) && level.getBlockState(at.offset(-1, 1, 0)) == stairs && level.getBlockState(at.offset(0, 1, 1)).is(Blocks.DANDELION),
                        "not given back: " + level.getBlockState(at.east()) + level.getBlockState(at.offset(-1, 1, 0)) + level.getBlockState(at.offset(0, 1, 1)));
                check(zones.zones().isEmpty() && level.getBlockState(at).is(Blocks.GRASS_BLOCK), zones.zones().size() + " left, ground " + level.getBlockState(at));
            } finally {
                zones.zones().clear();
                Profiles.change(player.server, Toggle.CORRUPTION, false);
                player.server.getPlayerList().remove(player);
            }
            helper.succeed();
        });
    }

    /** A block that was laid while the event sleeps: broken in time it is nothing, left alone it wakes the event up. The table sees the one under it. */
    @GameTest(template = "empty", timeoutTicks = 200, batch = "corruption_seed")
    public static void aBlockWakesTheEventUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 3, 4));
        CorruptedZones zones = CorruptedZones.of(level);
        try {
            level.setBlockAndUpdate(at, ModBlocks.CORRUPTED_BLOCK.get().defaultBlockState());
            zones.sow(at);
            for (int i = 0; i < 20; i++) zones.tick(level);
            check(zones.zones().size() == 1 && !Corruption.active(level), "asleep: " + zones.zones().size());
            level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            zones.tick(level);
            check(zones.zones().isEmpty(), "broken, and still there");

            level.setBlockAndUpdate(at, ModBlocks.CORRUPTED_BLOCK.get().defaultBlockState());
            level.setBlockAndUpdate(at.above(), ModBlocks.PURIFICATION_TABLE.get().defaultBlockState());
        } catch (RuntimeException failed) {
            zones.zones().clear();
            throw failed;
        }
        helper.runAfterDelay(60, () -> tableAndSpread(helper, level, at, zones));
    }

    private static void tableAndSpread(GameTestHelper helper, ServerLevel level, BlockPos at, CorruptedZones zones) {
        try {
            check(zones.zones().size() == 1, "the table does not see the block under it");
            for (int i = 0; i < 2000 && !Corruption.active(level); i++) zones.tick(level);
            check(Corruption.active(level) && zones.zones().get(0).radius() >= 2, "the event sleeps on");
            zones.zones().get(0).purify(CorruptedZones.PUSH);
            for (int i = 0; i < 2000 && !zones.zones().isEmpty(); i++) zones.tick(level);
            check(!Corruption.active(level), "the event goes on without any land");
            check(level.getBlockState(at).isAir() && level.getBlockState(at.above()).is(ModBlocks.PURIFICATION_TABLE.get()), "left: " + level.getBlockState(at));
        } finally {
            zones.zones().clear();
            Profiles.change(level.getServer(), Toggle.CORRUPTION, false);
        }
        helper.succeed();
    }

    /** Nothing of the corruption is found without it, but by one event of the lucky block of November. */
    @GameTest(template = "empty", batch = "corruption_items")
    public static void itsItemsNeedTheEvent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item[] some = {ModItems.PERFECT_PURIFITE.get(), ModItems.CORRUPTED_POWDER.get(), ModBlocks.PURIFICATION_TABLE.get().asItem(), ModItems.SYMBIOTIUM.get()};
        try {
            for (boolean on : new boolean[] {false, true, false}) {
                Profiles.change(level.getServer(), Toggle.CORRUPTION, on);
                for (Item item : some) {
                    check(BedrockContent.allows(Profiles.server(), item) == on && BedrockContent.of(new ItemStack(item)).isEmpty() != on, on + " " + item);
                    if (item != ModItems.CORRUPTED_POWDER.get()) check(level.getRecipeManager().getRecipes().stream().anyMatch(recipe -> recipe.getResultItem(level.registryAccess()).is(item)) == on, on + " recipe of " + item);
                }
                var events = LuckyPool.NOVEMBER.happening(Profiles.server());
                check(events.stream().anyMatch(event -> event.id().equals("corruption")) && events.stream().anyMatch(event -> event.id().equals("epee_corrompue")) == on, on + " events");
            }
            for (int i = 0; i < 200; i++) check(CorruptedContent.has(CorruptedContent.prize(level.random).getItem()), "prize");
        } finally {
            Profiles.change(level.getServer(), Toggle.CORRUPTION, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "corruption_spawns")
    public static void monstersOfTheLandComeCorrupted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos foot = helper.absolutePos(new BlockPos(4, 1, 4));
        // on the surface: the land is not what lies deep under it
        BlockPos at = foot.atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, foot.getX(), foot.getZ()) + 1);
        AABB around = new AABB(at).inflate(4);
        try {
            check(turned(level, at, around, MobSpawnType.NATURAL) == 0, "corrupted without the event");
            Profiles.change(level.getServer(), Toggle.CORRUPTION, true);
            check(turned(level, at, around, MobSpawnType.NATURAL) == 0, "corrupted away from the land");
            CorruptedZones.of(level).start(at);
            int natural = turned(level, at, around, MobSpawnType.NATURAL);
            check(natural == 200, "corrupted out of 200: " + natural);
            check(turned(level, at, around, MobSpawnType.SPAWNER) == 0, "a spawner was changed");
        } finally {
            CorruptedZones.of(level).zones().clear();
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
