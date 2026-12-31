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
    static final List<String> NAMES = List.of("lucky_idle", "lucky_roll", "lucky_done", "lucky_kinds", "lucky_events", "details", "plan_hold", "plan_set", "grinder_open", "dun_gestures", "dun_powers", "dun_foes", "dun_jars", "dun_chest", "tabs_1", "tabs_2", "curios", "bedrock_off", "bedrock_on", "trees");
    private static BlockPos pos;

    private MorePhotos() {}

    static void server(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        if (name.equals("lucky_idle")) {
            pos = player.blockPosition().above(4);
            level.setBlockAndUpdate(pos, ModBlocks.PALADIUM_LUCKY_BLOCK.get().defaultBlockState());
        }
        if (name.startsWith("tabs_") || name.equals("curios")) player.setGameMode(name.equals("curios") ? net.minecraft.world.level.GameType.SURVIVAL : net.minecraft.world.level.GameType.CREATIVE);
        if (name.equals("curios")) {
            player.getInventory().add(new ItemStack(ModItems.PALADIUM_BIG_RING.get()));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.PALADIUM_CHESTPLATE.get()));
        }
        if (name.startsWith("bedrock_")) {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            net.mew.repalamod.profile.Profiles.change(player.server, net.mew.repalamod.profile.Toggle.BEDROCK_CONTENT, name.endsWith("on"));
        }
        if (name.equals("trees")) trees(player);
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
        if (step == 12 && (name.startsWith("tabs_") || name.startsWith("bedrock_"))) minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(minecraft.player, minecraft.player.connection.enabledFeatures(), true));
        if (step == 12 && name.equals("curios")) minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player));
        if (step == 20 && !name.equals("tabs_1") && (name.startsWith("tabs_") || name.startsWith("bedrock_"))) button(minecraft, ">");
        if (step == 24 && (name.equals("tabs_2") || name.startsWith("bedrock_"))) {
            // the last tab of the mod, or the first one
            double x = (minecraft.getWindow().getGuiScaledWidth() - 195) / 2.0 + 13 + (name.equals("tabs_2") ? 4 * 27 : 0), y = (minecraft.getWindow().getGuiScaledHeight() - 136) / 2.0 - 14;
            minecraft.screen.mouseClicked(x, y, 0);
            minecraft.screen.mouseReleased(x, y, 0);
            if (name.startsWith("bedrock_")) minecraft.screen.mouseScrolled(x, y + 60, -3);
        }
        if (step == 22 && name.equals("curios")) button(minecraft, "curios");
        if (step == 4 && name.equals("trees")) minecraft.setScreen(null);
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

    /** By its words or by the name of its class. */
    private static void button(Minecraft minecraft, String wanted) {
        for (var child : List.copyOf(minecraft.screen.children())) {
            if (child instanceof net.minecraft.client.gui.components.AbstractButton button && (button.getMessage().getString().equals(wanted) || button.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains(wanted))) {
                button.onPress();
                return;
            }
        }
        net.mew.repalamod.RepalamodMod.LOGGER.error("no button {} among {}", wanted, minecraft.screen.children());
    }

    /** The wild trees of the mod, then the golden ones. */
    private static void trees(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos corner = new BlockPos(player.getBlockX() & ~15, 200, (player.getBlockZ() & ~15) + 64);
        for (BlockPos at : BlockPos.betweenClosed(corner.offset(-26, -1, -6), corner.offset(26, 14, 22))) level.setBlock(at, (at.getY() < 200 ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
        var features = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE);
        int shown = 0;
        for (var entry : features.entrySet()) {
            String id = entry.getKey().location().getPath();
            if (!entry.getKey().location().getNamespace().equals("repalamod") || !(id.contains("tree") || id.contains("shiny"))) continue;
            BlockPos at = corner.offset(-22 + shown % 5 * 11, 0, shown / 5 * 12);
            net.mew.repalamod.RepalamodMod.LOGGER.info("PROBE tree {} {}", id, entry.getValue().place(level, level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(4), at));
            shown++;
        }
        player.teleportTo(level, corner.getX() + 0.5, 210, corner.getZ() - 20, 0, 12);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    static void press(Minecraft minecraft, double x, double y) {
        if (minecraft.screen != null) minecraft.screen.mouseClicked(x, y, 0);
    }
}
