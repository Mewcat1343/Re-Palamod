package net.mew.repalamod.gametest;

import net.mew.repalamod.client.lucky.LuckyScreen;
import net.mew.repalamod.client.lucky.LuckyStatsScreen;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.content.lucky.LuckyStats;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** More scenes for {@link ScreenPhotos}: what the server prepares, then what the client does at each tick. */
final class MorePhotos {
    static final List<String> NAMES = List.of("lucky_idle", "lucky_roll", "lucky_done", "lucky_kinds", "lucky_events");
    private static BlockPos pos;

    private MorePhotos() {}

    static void server(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        if (name.equals("lucky_idle")) {
            pos = player.blockPosition().above(4);
            level.setBlockAndUpdate(pos, ModBlocks.PALADIUM_LUCKY_BLOCK.get().defaultBlockState());
        }
        if (name.equals("lucky_kinds")) {
            level.removeBlock(pos, false);
            for (int i = 0; i < 40; i++) LuckyStats.of(level.getServer()).discover(player, LuckyPool.PALADIUM.events().get(i * 2));
        }
    }

    static void client(Minecraft minecraft, String name, int step) {
        if (step != 5) return;
        switch (name) {
            case "lucky_idle" -> minecraft.setScreen(new LuckyScreen(pos));
            case "lucky_roll" -> press(minecraft, minecraft.getWindow().getGuiScaledWidth() / 2 - 52, minecraft.getWindow().getGuiScaledHeight() / 2 + 107 - 23);
            case "lucky_kinds" -> minecraft.setScreen(new LuckyStatsScreen(null, null));
            case "lucky_events" -> minecraft.setScreen(new LuckyStatsScreen(null, LuckyPool.PALADIUM));
            default -> {}
        }
    }

    static void press(Minecraft minecraft, double x, double y) {
        if (minecraft.screen != null) minecraft.screen.mouseClicked(x, y, 0);
    }
}
