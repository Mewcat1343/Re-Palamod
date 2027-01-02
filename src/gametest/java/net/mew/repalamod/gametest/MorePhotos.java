package net.mew.repalamod.gametest;

import net.mew.repalamod.client.DetailsClient;
import net.mew.repalamod.client.grinder.GrinderBlueprint;
import net.mew.repalamod.client.grinder.GrinderModel;
import net.mew.repalamod.client.lucky.LuckyScreen;
import net.mew.repalamod.client.lucky.LuckyStatsScreen;
import net.mew.repalamod.content.alchemy.ExtractorBlock;
import net.mew.repalamod.content.alchemy.GlueBlock;
import net.mew.repalamod.content.alchemy.Glueball;
import net.mew.repalamod.content.alchemy.Sap;
import net.mew.repalamod.content.alchemy.TappedLogBlock;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/** More scenes for {@link ScreenPhotos}: what the server prepares, then what the client does at each tick. */
final class MorePhotos {
    static final List<String> NAMES = List.of("al_order", "al_order_in", "al_chaos", "al_chaos_in", "al_gear", "al_choice", "al_page", "l7_slide", "l7_wake", "l7_hold", "l7_ceiling", "v5_items", "v5_chunk", "n4_geodes", "n4_totem", "n4_corruption", "n4_purify", "n4_cracker", "n4_crusher", "n4_stable", "n4_sets", "n4_finder", "n4_overlay", "n4_stains", "n4_guard", "n4_hall", "n4_way", "n4_halls", "lucky_idle", "lucky_roll", "lucky_done", "lucky_kinds", "lucky_events", "details", "plan_hold", "plan_set", "grinder_open", "dun_gestures", "dun_powers", "dun_foes", "dun_jars", "dun_chest", "tabs_1", "tabs_2", "curios", "bedrock_off", "bedrock_on", "trees", "l3_blocks", "l3_pads", "l3_bridge", "l3_radio", "l3_antique", "l3_upside", "l3_blur", "l3_patch", "l3_cow", "l3_hint", "mt_wild", "mt_barn", "mt_stable", "mt_home", "mt_bags", "mt_dig", "mt_fly", "cv_plains", "cv_stone", "cv_toxic", "cv_aquatic", "cv_volcanic", "cv_room", "cv_gear", "sap_taps", "sap_tank", "options", "gg_row", "gg_blocks", "gg_profile", "gg_bags", "gg_tree", "gg_tree_top", "gg_choice0", "gg_choice1", "gg_choice2", "gg_rename", "gg_keeper", "gg_food", "gg_book", "gg_box", "gg_box_plan");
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
        if (name.startsWith("al_")) net.mew.repalamod.content.alignment.AlignmentPhotos.server(player, name.substring(3));
        if (name.startsWith("sap_")) saps(player, name.equals("sap_tank"));
        if (name.startsWith("l3_")) third(player, name.substring(3));
        if (name.startsWith("l7_")) {
            BlockPos floor = player.blockPosition().atY(150);
            for (BlockPos at : BlockPos.betweenClosed(floor.offset(-6, -1, -6), floor.offset(6, 5, 6))) level.setBlockAndUpdate(at, (at.getY() < floor.getY() || at.getY() == floor.getY() + 3 && name.equals("l7_ceiling") ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
            player.getInventory().clearContent();
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, 20, 5);
            if (name.equals("l7_ceiling")) player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(ModItems.SLIMY_HELMET.get()));
            if (name.equals("l7_hold")) {
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.EPIC_GEODE.get()));
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.PLAYER_HEAD));
            }
        }
        if (name.equals("v5_items")) {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getInventory().clearContent();
            var access = level.registryAccess();
            var pattern = access.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN).holders().findFirst().orElseThrow();
            var armor = List.of(ModItems.PALADIUM_HELMET, ModItems.PALADIUM_CHESTPLATE, ModItems.PALADIUM_LEGGINGS, ModItems.PALADIUM_BOOTS);
            access.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL).holders().forEach(material -> {
                int slot = player.getInventory().getFreeSlot();
                if (slot < 0) return;
                ItemStack piece = new ItemStack(armor.get(slot % 4).get());
                net.minecraft.world.item.armortrim.ArmorTrim.setTrim(access, piece, new net.minecraft.world.item.armortrim.ArmorTrim(material, pattern));
                player.getInventory().setItem(slot, piece);
            });
            for (String id : List.of("common_geode", "rare_geode", "epic_geode", "legendary_geode", "opened_common_geode", "opened_rare_geode", "opened_epic_geode", "opened_legendary_geode")) {
                player.getInventory().add(new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(net.mew.repalamod.RepalamodMod.id(id))));
            }
            player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.STONE));
        }
        if (name.equals("v5_chunk")) {
            level.setBlockAndUpdate(player.blockPosition().above(5), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
            net.mew.repalamod.content.gadget.FieldGadgets.analyseChunk(player, ItemStack.EMPTY);
        }
        if (name.startsWith("mt_")) net.mew.repalamod.content.mount.MountPhotos.scene(player, name.substring(3));
        if (name.startsWith("n4_")) FourthPhotos.scene(player, name.substring(3));
        if (name.startsWith("gg_")) net.mew.repalamod.content.golem.GolemPhotos.scene(player, name.substring(3));
        if (name.startsWith("cv_")) net.mew.repalamod.content.cave.CavePhotos.scene(player, name.substring(3));
        if (name.startsWith("dun_")) net.mew.repalamod.content.expedition.DungeonPhotos.scene(player, name.substring(4));
        if (name.startsWith("plan_")) plan(player, name.equals("plan_set"));
        if (name.equals("lucky_kinds")) {
            level.removeBlock(pos, false);
            for (int i = 0; i < 40; i++) LuckyStats.of(level.getServer()).discover(player, LuckyPool.PALADIUM.events().get(i * 2));
        }
    }

    /** The blocks of the third list. */
    private static void third(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        BlockPos corner = new BlockPos(player.getBlockX(), 210, player.getBlockZ());
        player.removeAllEffects();
        if (name.equals("blocks")) {
            pos = corner;
            for (BlockPos at : BlockPos.betweenClosed(corner.offset(-9, -1, -9), corner.offset(9, 6, 9))) level.setBlockAndUpdate(at, (at.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
            List<net.minecraft.world.level.block.Block> row = List.of(ModBlocks.CRUSHER.get(), ModBlocks.ELEVATOR.get(), ModBlocks.FERTILE_SOIL.get(), ModBlocks.GOLDEN_TANK.get(), ModBlocks.AMETHYST_TANK.get(), ModBlocks.TITANE_TANK.get(), ModBlocks.PALADIUM_TANK.get(),
                    ModBlocks.PALADIUM_LUCKY_BLOCK.get(), ModBlocks.LEGACY_PALADIUM_LUCKY_BLOCK.get(), ModBlocks.FAKE_PALADIUM_BLOCK.get());
            for (int i = 0; i < row.size(); i++) level.setBlockAndUpdate(corner.offset(i - 5, 0, 0), row.get(i).defaultBlockState());
            for (int i = 0; i < 4; i++) ((net.mew.repalamod.content.machine.TankBlockEntity) level.getBlockEntity(corner.offset(i - 2, 0, 0))).tank().fill(new net.minecraftforge.fluids.FluidStack(i % 2 == 0 ? net.minecraft.world.level.material.Fluids.WATER : net.minecraft.world.level.material.Fluids.LAVA, 12000 + 9000 * i), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            level.setBlockAndUpdate(corner.offset(-3, 0, 3), ModBlocks.CRUSHER.get().defaultBlockState());
        }
        if (name.equals("pads")) {
            var states = ModBlocks.SLIMEPAD.get().getStateDefinition().getPossibleStates();
            for (int i = -5; i < 5; i++) level.removeBlock(pos.offset(i, 0, 0), false);
            for (int i = 0; i < 24; i++) level.setBlockAndUpdate(pos.offset(i % 12 - 6, 0, i / 12 * 2 - 1), states.get(i * states.size() / 24));
            for (int i = 0; i < 16; i++) level.setBlockAndUpdate(pos.offset(i % 8 - 4, i / 8, 6), ModBlocks.ELEVATOR.get().defaultBlockState().setValue(net.mew.repalamod.content.block.ElevatorBlock.COLOR, net.minecraft.world.item.DyeColor.values()[i]));
        }
        if (name.equals("bridge")) {
            level.setBlockAndUpdate(pos.above(4), ModBlocks.DRAWBRIDGE.get().defaultBlockState());
            var inside = (net.mew.repalamod.content.machine.DrawbridgeBlockEntity) level.getBlockEntity(pos.above(4));
            for (int i = 0; i < 7; i++) inside.items.setStackInSlot(i, new ItemStack(Blocks.STONE_BRICKS));
            level.getBlockState(pos.above(4)).use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos.above(4)), Direction.NORTH, pos.above(4), false));
        }
        if (name.equals("antique")) {
            player.getInventory().clearContent();
            for (var piece : List.of(ModItems.ANTIQUE_HELMET, ModItems.ANTIQUE_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS, ModItems.DUNGEON_LEATHER_BACKPACK, ModItems.DUNGEON_ROBUST_BACKPACK, ModItems.DUNGEON_EXPERT_BACKPACK)) player.getInventory().add(new ItemStack(piece.get()));
        }
        var effect = switch (name) {
            case "upside" -> net.mew.repalamod.registry.ModEffects.UPSIDE_DOWN;
            case "blur" -> net.mew.repalamod.registry.ModEffects.SILENT_FILM;
            case "patch" -> net.mew.repalamod.registry.ModEffects.EYE_PATCH;
            case "cow" -> net.mew.repalamod.registry.ModEffects.COW;
            default -> null;
        };
        if (effect != null) player.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect.get(), 1200));
        if (name.equals("hint")) player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 5.0, 180, 10);
        else player.teleportTo(level, pos.getX() - 0.5, pos.getY() + 2.5, pos.getZ() - 6.5, 0, 28);
        if (name.equals("hint")) {
            level.setBlockAndUpdate(pos.offset(0, 1, 2), ModBlocks.PALADIUM_TANK.get().defaultBlockState());
            ((net.mew.repalamod.content.machine.TankBlockEntity) level.getBlockEntity(pos.offset(0, 1, 2))).tank().fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 77000), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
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

    private static void shot(Minecraft minecraft, String name) {
        net.minecraft.client.Screenshot.grab(minecraft.gameDirectory, "screen-" + name + ".png", minecraft.getMainRenderTarget(), message -> {});
    }

    /** Scenes of the seventh list: the antique armour wakes up, a geode beside a head, and a player under a ceiling. */
    private static void seventh(Minecraft minecraft, String name, int step) {
        if (step == 4) minecraft.setScreen(null);
        boolean wake = name.equals("l7_wake"), slide = name.equals("l7_slide");
        if (slide && step == 10) minecraft.setScreen(new net.mew.repalamod.client.hub.MenuScreen());
        if (slide && step > 10 && step < 17) shot(minecraft, "l7_slide_" + step);
        if (step == 5 && !slide && !name.equals("l7_hold") || step == 34 && name.equals("l7_hold")) minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        if (step == 32 && name.equals("l7_hold")) shot(minecraft, "l7_hand");
        if (wake && step == 8) minecraft.getSingleplayerServer().execute(() -> {
            ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            for (var piece : List.of(ModItems.ANTIQUE_HELMET, ModItems.ANTIQUE_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS)) player.setItemSlot(((net.minecraft.world.item.ArmorItem) piece.get()).getEquipmentSlot(), new ItemStack(piece.get()));
        });
        if (wake && List.of(14, 20, 26, 32, 38, 44).contains(step)) shot(minecraft, "l7_wake_" + step);
        if (name.equals("l7_ceiling") && step == 10) minecraft.options.keyJump.setDown(true);
        if (name.equals("l7_ceiling") && step % 8 == 0) net.mew.repalamod.RepalamodMod.LOGGER.info("CEILING {} y {} ground {}", step, minecraft.player.getY(), minecraft.player.onGround());
        if (step == 49) {
            minecraft.options.keyJump.setDown(false);
            minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
    }

    static void client(Minecraft minecraft, String name, int step) {
        if (name.startsWith("l7_")) seventh(minecraft, name, step);
        if (name.startsWith("al_")) net.mew.repalamod.content.alignment.AlignmentPhotos.client(minecraft, name.substring(3), step);
        if (name.startsWith("gg_")) net.mew.repalamod.content.golem.GolemPhotos.client(minecraft, name.substring(3), step);
        if (step == 12 && (name.startsWith("tabs_") || name.startsWith("bedrock_"))) minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(minecraft.player, minecraft.player.connection.enabledFeatures(), true));
        if (step == 12 && (name.equals("curios") || name.equals("v5_items"))) minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player));
        if (step == 20 && !name.equals("tabs_1") && (name.startsWith("tabs_") || name.startsWith("bedrock_"))) button(minecraft, ">");
        if (step == 24 && (name.equals("tabs_2") || name.startsWith("bedrock_"))) {
            // the last tab of the mod, or the first one
            double x = (minecraft.getWindow().getGuiScaledWidth() - 195) / 2.0 + 13 + (name.equals("tabs_2") ? 4 * 27 : 0), y = (minecraft.getWindow().getGuiScaledHeight() - 136) / 2.0 - 14;
            minecraft.screen.mouseClicked(x, y, 0);
            minecraft.screen.mouseReleased(x, y, 0);
            if (name.startsWith("bedrock_")) minecraft.screen.mouseScrolled(x, y + 60, -3);
        }
        if (step == 22 && name.equals("curios")) button(minecraft, "curios");
        if (step == 4 && (name.equals("trees") || name.startsWith("sap_"))) minecraft.setScreen(null);
        if (step == 4 && name.equals("options")) minecraft.setScreen(new net.minecraft.client.gui.screens.OptionsScreen(null, minecraft.options));
        if (name.startsWith("n4_") && step == 20 && !(minecraft.screen instanceof net.mew.repalamod.client.gui.PaladiumScreen<?>)) minecraft.setScreen(null);
        if (name.equals("n4_cracker") && step == 25 && minecraft.screen instanceof net.mew.repalamod.client.cave.GeodeCrackerScreen open) minecraft.gameMode.handleInventoryButtonClick(open.getMenu().containerId, 0);
        if (name.startsWith("l3_") && step == 4 && !name.equals("l3_bridge")) minecraft.setScreen(null);
        if ((name.equals("mt_dig") || name.equals("mt_fly")) && step == 5) minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        if (name.equals("mt_fly") && step == 8) minecraft.options.keyJump.setDown(true);
        if ((name.equals("mt_dig") || name.equals("mt_fly")) && step == 49) {
            minecraft.options.keyJump.setDown(false);
            minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (name.equals("l3_cow") && step == 10) minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        if (name.equals("l3_cow") && step == 49) minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        if (step != 5) return;
        switch (name) {
            case "lucky_idle" -> minecraft.setScreen(new LuckyScreen(pos));
            case "lucky_roll" -> press(minecraft, minecraft.getWindow().getGuiScaledWidth() / 2 - 52, minecraft.getWindow().getGuiScaledHeight() / 2 + 107 - 23);
            case "lucky_kinds" -> minecraft.setScreen(new LuckyStatsScreen(null, null));
            case "lucky_events" -> minecraft.setScreen(new LuckyStatsScreen(null, LuckyPool.PALADIUM));
            case "dun_gestures", "dun_powers", "dun_foes", "dun_jars" -> minecraft.setScreen(null);
            case "dun_chest" -> minecraft.setScreen(new net.mew.repalamod.client.expedition.ExpeditionResultScreen(new net.mew.repalamod.content.expedition.ExpeditionNetwork.Result(true, true, 0, 0, 0,
                    List.of(new net.mew.repalamod.content.expedition.ExpeditionNetwork.Card(net.mew.repalamod.content.expedition.Rarity.EPIC, new ItemStack(ModItems.DUNGEON_ROBUST_BACKPACK.get()))))));
            case "mt_home" -> minecraft.setScreen(new net.mew.repalamod.client.mount.MountScreen());
            case "l3_radio" -> minecraft.setScreen(new net.mew.repalamod.client.gadget.AdminRadioScreen());
            case "l3_antique" -> minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player));
            case "details" -> minecraft.setScreen(new Tips());
            case "plan_hold" -> {
                GrinderBlueprint.clear();
                GrinderBlueprint.toggle(GrinderStructure.SHAPE);
            }
            case "plan_set" -> {
                minecraft.setScreen(null);
                GrinderBlueprint.show(GrinderStructure.SHAPE, pos, Direction.SOUTH);
            }
            case "grinder_open" -> minecraft.setScreen(new Screen(Component.empty()) {
                @Override
                public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                    GrinderModel.turning(GrinderStructure.SHAPE, g, 100, 90, 24, 30, 25, 0.5F);
                    GrinderModel.turning(GrinderStructure.SHAPE, g, 300, 90, 24, 200, 25, 1);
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

    /** Taps at work, logs in every state, puddles; then a tank of sap in sight. */
    private static void saps(ServerPlayer player, boolean tank) {
        ServerLevel level = player.serverLevel();
        BlockPos corner = new BlockPos(player.getBlockX() & ~15, 200, (player.getBlockZ() & ~15) - 64);
        if (tank) {
            player.teleportTo(level, pos.getX() + 0.5, 200, pos.getZ() - 2.6, 0, 22);
            return;
        }
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        for (BlockPos at : BlockPos.betweenClosed(corner.offset(-8, -1, -8), corner.offset(8, 7, 6))) level.setBlock(at, (at.getY() < 200 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
        for (Sap sap : Sap.values()) {
            BlockPos log = corner.offset(-4 + 2 * sap.ordinal(), 1, 1), tap = log.north();
            level.setBlockAndUpdate(log.below(), sap.wood().log().get().defaultBlockState());
            level.setBlockAndUpdate(log, sap.wood().log().get().defaultBlockState());
            level.setBlockAndUpdate(log.above(), ModBlocks.TAPPED_LOG.get().defaultBlockState().setValue(TappedLogBlock.WOOD, sap).setValue(TappedLogBlock.SAP, 35 - 8 * sap.ordinal()));
            level.setBlockAndUpdate(log.above(2), ModBlocks.TAPPED_LOG.get().defaultBlockState().setValue(TappedLogBlock.WOOD, sap).setValue(TappedLogBlock.SAP, 18).setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(tap, ModBlocks.EXTRACTOR.get().defaultBlockState().setValue(ExtractorBlock.FACING, Direction.NORTH));
            ItemStack flask = new ItemStack(ModItems.FLASK_BOTTLE.get());
            net.mew.repalamod.content.treasure.FlaskItem.fill(flask, new net.minecraftforge.fluids.FluidStack(sap.fluid(), 167 * sap.ordinal()), false);
            player.setItemInHand(InteractionHand.MAIN_HAND, flask);
            level.getBlockState(tap).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(tap.getCenter(), Direction.NORTH, tap, false));
            level.setBlockAndUpdate(corner.offset(-4 + 2 * sap.ordinal(), 0, -2), ModBlocks.GLUE.get().defaultBlockState().setValue(GlueBlock.BALL, Glueball.values()[sap.ordinal() * 2 + 1]));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PURPLE_GLUEBALL.get()));
        BlockPos other = corner.offset(4, 0, 64);
        for (BlockPos at : BlockPos.betweenClosed(other.offset(-5, -1, -5), other.offset(5, 5, 5))) level.setBlock(at, (at.getY() < 200 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
        pos = other;
        level.setBlockAndUpdate(other, ModBlocks.PALADIUM_TANK.get().defaultBlockState());
        ((net.mew.repalamod.content.machine.TankBlockEntity) level.getBlockEntity(other)).tank().fill(new net.minecraftforge.fluids.FluidStack(Sap.OSTRYA.fluid(), 12500), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        player.teleportTo(level, corner.getX() + 0.5, 200, corner.getZ() - 3.6, 0, 2);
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
