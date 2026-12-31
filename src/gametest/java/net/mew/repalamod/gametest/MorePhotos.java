package net.mew.repalamod.gametest;

import net.mew.repalamod.client.DetailsClient;
import net.mew.repalamod.client.grinder.GrinderBlueprint;
import net.mew.repalamod.client.grinder.GrinderModel;
import net.mew.repalamod.client.lucky.LuckyScreen;
import net.mew.repalamod.client.lucky.LuckyStatsScreen;
import net.mew.repalamod.content.grinder.GrinderStructure;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.content.lucky.LuckyStats;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** More scenes for {@link ScreenPhotos}: what the server prepares, then what the client does at each tick. */
final class MorePhotos {
    static final List<String> NAMES = List.of("lucky_idle", "lucky_roll", "lucky_done", "lucky_kinds", "lucky_events", "details", "plan_hold", "plan_set", "grinder_open", "dun_gestures", "dun_powers", "dun_foes", "dun_jars", "dun_chest");
    private static BlockPos pos;

    private MorePhotos() {}

    static void server(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        if (name.equals("lucky_idle")) {
            pos = player.blockPosition().above(4);
            level.setBlockAndUpdate(pos, ModBlocks.PALADIUM_LUCKY_BLOCK.get().defaultBlockState());
        }
        if (name.startsWith("dun_")) net.mew.repalamod.content.expedition.DungeonPhotos.scene(player, name.substring(4));
        if (name.startsWith("plan_")) plan(player, name.equals("plan_set"));
        if (name.equals("lucky_kinds")) {
            level.removeBlock(pos, false);
            for (int i = 0; i < 40; i++) LuckyStats.of(level.getServer()).discover(player, LuckyPool.PALADIUM.events().get(i * 2));
        }
    }

    private static void plan(ServerPlayer player, boolean started) {
        ServerLevel level = player.serverLevel();
        BlockPos corner = player.blockPosition().offset(0, 60, 0);
        for (BlockPos at : BlockPos.betweenClosed(corner.offset(-9, -1, -9), corner.offset(9, 6, 9))) level.setBlockAndUpdate(at, (at.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
        pos = corner.above();
        if (started) {
            int i = 0;
            for (var part : GrinderStructure.parts(Direction.SOUTH).entrySet()) {
                if (i++ < 12) level.setBlockAndUpdate(pos.offset(part.getKey()), part.getValue());
                else if (i == 16) level.setBlockAndUpdate(pos.offset(part.getKey()), Blocks.OAK_PLANKS.defaultBlockState());
            }
            player.getInventory().add(new ItemStack(ModBlocks.GRINDER_FRAME_BLOCK.get(), 9));
        }
        player.teleportTo(level, corner.getX() + 3.5, corner.getY() + 1, corner.getZ() + 5.5, 150, started ? 18 : 48);
    }

    static void client(Minecraft minecraft, String name, int step) {
        if (step != 5) return;
        switch (name) {
            case "lucky_idle" -> minecraft.setScreen(new LuckyScreen(pos));
            case "lucky_roll" -> press(minecraft, minecraft.getWindow().getGuiScaledWidth() / 2 - 52, minecraft.getWindow().getGuiScaledHeight() / 2 + 107 - 23);
            case "lucky_kinds" -> minecraft.setScreen(new LuckyStatsScreen(null, null));
            case "lucky_events" -> minecraft.setScreen(new LuckyStatsScreen(null, LuckyPool.PALADIUM));
            case "dun_gestures", "dun_powers", "dun_foes", "dun_jars" -> minecraft.setScreen(null);
            case "dun_chest" -> minecraft.setScreen(new net.mew.repalamod.client.expedition.ExpeditionResultScreen(new net.mew.repalamod.content.expedition.ExpeditionNetwork.Result(true, true, 0, 0, 0,
                    List.of(new net.mew.repalamod.content.expedition.ExpeditionNetwork.Card(net.mew.repalamod.content.expedition.Rarity.EPIC, new ItemStack(ModItems.DUNGEON_ROBUST_BACKPACK.get()))))));
            case "details" -> minecraft.setScreen(new Tips());
            case "plan_hold" -> {
                GrinderBlueprint.clear();
                GrinderBlueprint.toggle();
            }
            case "plan_set" -> {
                minecraft.setScreen(null);
                GrinderBlueprint.show(pos, Direction.SOUTH);
            }
            case "grinder_open" -> minecraft.setScreen(new Screen(Component.empty()) {
                @Override
                public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                    GrinderModel.turning(g, 100, 90, 24, 30, 25, 0.5F);
                    GrinderModel.turning(g, 300, 90, 24, 200, 25, 1);
                }
            });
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
