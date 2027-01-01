package net.mew.repalamod.content.gadget;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** What the chunk analyser finds in a chunk: its ores, its useful blocks and its containers, the most numerous first. */
public record ChunkAnalysis(List<Line> ores, List<Line> useful, List<Line> containers) {
    public record Line(Item item, int count) {}

    /** Opens the screen. Set by the client. */
    public static Consumer<ChunkAnalysis> onOpen = analysis -> {};

    static ChunkAnalysis of(LevelChunk chunk) {
        Map<Block, int[]> ores = blocks(), useful = blocks(), containers = blocks();
        for (LevelChunkSection section : chunk.getSections()) {
            if (section.hasOnlyAir()) continue;
            section.getStates().count((state, count) -> {
                if (state.is(Tags.Blocks.ORES)) add(ores, state, count);
                else if (useful(state)) add(useful, state, count);
            });
        }
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent()) add(containers, entity.getBlockState(), 1);
        }
        return new ChunkAnalysis(lines(ores), lines(useful), lines(containers));
    }

    private static boolean useful(BlockState state) {
        return state.is(Tags.Blocks.STORAGE_BLOCKS) || state.is(Tags.Blocks.OBSIDIAN) || state.is(BlockTags.ANVIL) || state.is(BlockTags.BEDS) || state.is(Blocks.SPAWNER) || state.is(Blocks.ENCHANTING_TABLE)
                || state.is(Blocks.ENDER_CHEST) || state.is(Blocks.BEACON) || state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.ANCIENT_DEBRIS);
    }

    private static Map<Block, int[]> blocks() {
        return new TreeMap<>(Comparator.comparing(BuiltInRegistries.BLOCK::getKey));
    }

    private static void add(Map<Block, int[]> counts, BlockState state, int count) {
        counts.computeIfAbsent(state.getBlock(), block -> new int[1])[0] += count;
    }

    private static List<Line> lines(Map<Block, int[]> counts) {
        List<Line> lines = new ArrayList<>();
        counts.forEach((block, count) -> {
            if (block.asItem() != Items.AIR) lines.add(new Line(block.asItem(), count[0]));
        });
        lines.sort(Comparator.comparingInt(Line::count).reversed());
        return lines;
    }

    static void show(ServerPlayer player) {
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), of(player.serverLevel().getChunkAt(player.blockPosition())));
    }

    private static void write(ChunkAnalysis analysis, FriendlyByteBuf buffer) {
        for (List<Line> lines : List.of(analysis.ores, analysis.useful, analysis.containers)) {
            buffer.writeCollection(lines, (out, line) -> {
                out.writeVarInt(Item.getId(line.item));
                out.writeVarInt(line.count);
            });
        }
    }

    private static List<Line> read(FriendlyByteBuf buffer) {
        return buffer.readList(in -> new Line(Item.byId(in.readVarInt()), in.readVarInt()));
    }

    public static void registerPackets() {
        RepalamodMod.addNetworkMessage(ChunkAnalysis.class, ChunkAnalysis::write, buffer -> new ChunkAnalysis(read(buffer), read(buffer), read(buffer)), (message, context) -> {
            if (context.get().getDirection().getReceptionSide().isClient()) context.get().enqueueWork(() -> onOpen.accept(message));
            context.get().setPacketHandled(true);
        });
    }
}
