package net.mew.repalamod.content.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Starts an event for the pictures. */
public final class EventPhotos {
    private EventPhotos() {}

    public static void show(ServerLevel level, BlockPos at, String kind) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-14, -7, -14), at.offset(14, 12, 14))) level.setBlock(pos, (pos.getY() == at.getY() - 1 ? Blocks.GRASS_BLOCK : pos.getY() < at.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        WorldEvents events = WorldEvents.of(level.getServer());
        if (events.kind() != null) events.over(level, events.pos(), events.kind(), null);
        events.announce(level, EventKind.byName(kind), at, 0);
    }

    /** Of a thousand random spots, how many suit an event. */
    public static int places(ServerLevel level, BlockPos around, int reach) {
        int found = 0;
        for (int i = 0; i < 1000; i++) if (WorldEvents.suits(level, around.getX() + level.random.nextInt(2 * reach) - reach, around.getZ() + level.random.nextInt(2 * reach) - reach)) found++;
        return found;
    }
}
