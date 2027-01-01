package net.mew.repalamod.gametest;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * With "-Drepalamod.worldProbe=10", generates two squares of chunks (around the spawn and in the nearest ocean), logs how
 * many blocks of the mod they hold, photographs a few finds, then closes the game.
 */
@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class WorldProbe {
    private static final int RADIUS = Integer.getInteger("repalamod.worldProbe", 0);
    private static final int TICKS_PER_VIEW = 160;

    private record View(String name, Vec3 eye, Vec3 target) {}

    private static final List<View> VIEWS = new ArrayList<>();
    private static volatile boolean counted;
    private static int ticks;

    private WorldProbe() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (RADIUS == 0 || counted || event.phase != TickEvent.Phase.END || event.getServer().getPlayerList().getPlayers().isEmpty()) return;
        ServerLevel level = event.getServer().overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        count(level, "spawn", spawn);
        var ocean = level.findClosestBiome3d(biome -> biome.is(BiomeTags.IS_DEEP_OCEAN), spawn, 6400, 64, 64);
        if (ocean != null) count(level, "ocean", ocean.getFirst());
        ServerLevel nether = event.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        if (nether != null) count(nether, "nether", BlockPos.ZERO);
        ServerLevel mine = event.getServer().getLevel(net.mew.repalamod.content.mining.MiningWorld.KEY);
        if (mine != null) count(mine, "mining", spawn);
        for (ServerLevel land : nether == null ? List.of(level) : List.of(level, nether)) dungeons(land, spawn);
        RepalamodMod.LOGGER.info("PROBE {} places for events around the spawn: {} of 1000", Profiles.server().preset(), net.mew.repalamod.content.event.EventPhotos.places(level, spawn, RADIUS * 16 - 16));
        level.setDayTime(6000);
        counted = true;
    }

    /** The closest dungeons to a few places, with their halls. */
    private static void dungeons(ServerLevel level, BlockPos spawn) {
        var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        var wanted = net.minecraft.core.HolderSet.direct(registry.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, RepalamodMod.id("dungeon"))));
        for (int i = 0; i < 5; i++) {
            BlockPos from = spawn.offset(1500 * i, 0, i % 2 * 1500);
            long start = System.currentTimeMillis();
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, wanted, from, 40, false);
            if (found == null) {
                RepalamodMod.LOGGER.info("PROBE dungeon {} from {}: none", level.dimension().location(), from.toShortString());
                continue;
            }
            BlockPos at = found.getFirst();
            long searched = System.currentTimeMillis() - start;
            var structure = wanted.get(0).value();
            var pieces = level.getChunk(at.getX() >> 4, at.getZ() >> 4).getStartForStructure(structure).getPieces();
            for (var piece : pieces) for (int x = piece.getBoundingBox().minX() >> 4; x <= piece.getBoundingBox().maxX() >> 4; x++) for (int z = piece.getBoundingBox().minZ() >> 4; z <= piece.getBoundingBox().maxZ() >> 4; z++) level.getChunk(x, z);
            {
                BlockPos pos = pieces.get(0).getBoundingBox().getCenter().atY(pieces.get(0).getBoundingBox().minY());
                RepalamodMod.LOGGER.info("PROBE dungeon {} {} found in {} ms, built in {} ms, {} blocks from {}: {} pieces {}", level.dimension().location(), pos.toShortString(), searched, System.currentTimeMillis() - start - searched, (int) Math.sqrt(pos.distSqr(from)), from.toShortString(), pieces.size(), level.getBlockState(pos.above()).getValues());
                Vec3 middle = Vec3.atCenterOf(pos);
                add("dungeon-" + level.dimension().location().getPath() + "-" + i, middle.add(45, level.dimensionType().hasCeiling() ? 9 : 55, 45), middle);
            }
        }
    }

    private static void count(ServerLevel level, String place, BlockPos center) {
        Map<String, Integer> found = new TreeMap<>();
        for (int x = -RADIUS; x < RADIUS; x++) {
            for (int z = -RADIUS; z < RADIUS; z++) {
                LevelChunk chunk = level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z);
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    String loot = block.saveWithoutMetadata().getString("LootTable");
                    if (loot.startsWith("repalamod:chests/")) found.merge(loot.substring(17), 1, Integer::sum);
                    if (loot.startsWith("repalamod:chests/sanctuary/") && level.dimensionType().hasSkyLight()) {
                        // from outside, behind the first chest
                        Vec3 at = Vec3.atCenterOf(block.getBlockPos());
                        add("sanctuary-" + loot.substring(27), at.add(16, 17, 16), at);
                    }
                }
                for (int i = 0; i < chunk.getSectionsCount(); i++) {
                    LevelChunkSection section = chunk.getSection(i);
                    if (!section.maybeHas(WorldProbe::ours)) continue;
                    BlockPos corner = chunk.getPos().getBlockAt(0, chunk.getSectionYFromSectionIndex(i) << 4, 0);
                    for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
                        BlockState state = section.getBlockState(pos.getX(), pos.getY(), pos.getZ());
                        if (!ours(state)) continue;
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        if (state.is(ModBlocks.EXPEDITION_GATE.get())) RepalamodMod.LOGGER.info("PROBE gate {} {} {}", place, corner.offset(pos).toShortString(), state.getValues());
                        if (found.merge(id, 1, Integer::sum) == 1 || state.is(ModBlocks.VAULT.get())) view(level, state, corner.offset(pos));
                    }
                }
            }
        }
        RepalamodMod.LOGGER.info("PROBE {} {} chunks={} {}", Profiles.server().preset(), place, 4 * RADIUS * RADIUS, found);
    }

    private static boolean ours(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(RepalamodMod.MODID);
    }

    private static void view(ServerLevel level, BlockState state, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (state.is(ModBlocks.VAULT.get())) {
            boolean tower = level.getBlockState(pos.below()).is(Blocks.DARK_PRISMARINE);
            add(tower ? "tower-bottom" : "vault", at.add(-3.5, 2, -3.5), at);
            if (!tower) return;
            Vec3 roof = new Vec3(at.x, level.getSeaLevel(), at.z);
            add("tower-outside", roof.add(-16, 12, -16), roof);
            add("tower-floor", at.add(-4, 7, -2), at.add(0, 5, 0));
        } else if (id.endsWith("_log") && !id.startsWith("stripped")) {
            add("tree-" + id, at.add(-13, 8, -13), at.add(0, 3, 0));
        }
    }

    /** The first of each kind is enough. */
    private static void add(String name, Vec3 eye, Vec3 target) {
        if (VIEWS.stream().noneMatch(view -> view.name.equals(name))) VIEWS.add(new View(name, eye, target));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!counted || event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        int index = ticks / TICKS_PER_VIEW, step = ticks++ % TICKS_PER_VIEW;
        if (index >= VIEWS.size()) {
            minecraft.stop();
            return;
        }
        View view = VIEWS.get(index);
        if (step == 0) {
            minecraft.options.hideGui = true;
            minecraft.setScreen(null);
            minecraft.getSingleplayerServer().execute(() -> look(minecraft.getSingleplayerServer().getPlayerList().getPlayers().get(0), view));
        } else if (step == TICKS_PER_VIEW - 5) {
            Screenshot.grab(minecraft.gameDirectory, "probe-" + view.name + ".png", minecraft.getMainRenderTarget(), message -> {});
        }
    }

    private static void look(ServerPlayer player, View view) {
        player.setGameMode(GameType.SPECTATOR);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false));
        Vec3 line = view.target.subtract(view.eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-line.x, line.z)), pitch = (float) -Math.toDegrees(Math.atan2(line.y, line.horizontalDistance()));
        player.teleportTo(view.name.contains("nether") ? player.server.getLevel(net.minecraft.world.level.Level.NETHER) : player.server.overworld(), view.eye.x, view.eye.y - player.getEyeHeight(), view.eye.z, yaw, pitch);
    }
}
