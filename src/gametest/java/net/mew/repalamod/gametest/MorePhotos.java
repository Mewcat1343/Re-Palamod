package net.mew.repalamod.gametest;

import net.mew.repalamod.client.DetailsClient;
import net.mew.repalamod.client.lucky.LuckyScreen;
import net.mew.repalamod.client.lucky.LuckyStatsScreen;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.content.lucky.LuckyStats;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/** More scenes for {@link ScreenPhotos}: what the server prepares, then what the client does at each tick. */
final class MorePhotos {
    static final List<String> NAMES = List.of("lucky_idle", "lucky_roll", "lucky_done", "lucky_kinds", "lucky_events", "details");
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
            case "details" -> minecraft.setScreen(new Tips());
            default -> {}
        }
    }

    /** Each tooltip as it is, then with the key of the details held. */
    private static final class Tips extends Screen {
        private Tips() {
            super(Component.empty());
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int y = 24;
            for (var item : List.of(ModItems.LUCKY_SWORD, ModItems.PALADIUM_BIG_RING, ModItems.MAGIC_POTION, ModItems.HANG_GLIDER)) y += row(g, new ItemStack(item.get()), y);
            row(g, new ItemStack(ModBlocks.PALADIUM_LUCKY_BLOCK.get()), y);
        }

        private int row(GuiGraphics g, ItemStack stack, int y) {
            List<Component> plain = stack.getTooltipLines(null, TooltipFlag.NORMAL), held = new ArrayList<>(List.of(stack.getHoverName()));
            stack.getItem().appendHoverText(stack, null, held, TooltipFlag.NORMAL);
            DetailsClient.apply(stack, held, true);
            g.renderComponentTooltip(font, plain, 0, y);
            g.renderComponentTooltip(font, held, 200, y);
            return Math.max(plain.size(), held.size()) * 10 + 10;
        }
    }

    static void press(Minecraft minecraft, double x, double y) {
        if (minecraft.screen != null) minecraft.screen.mouseClicked(x, y, 0);
    }
}
