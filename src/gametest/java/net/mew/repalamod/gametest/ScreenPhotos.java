package net.mew.repalamod.gametest;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.expedition.ExpeditionCardsScreen;
import net.mew.repalamod.client.expedition.ExpeditionLobbyScreen;
import net.mew.repalamod.client.expedition.ExpeditionResultScreen;
import net.mew.repalamod.client.hub.FactionScreen;
import net.mew.repalamod.client.hub.MarketScreen;
import net.mew.repalamod.client.hub.ShopScreen;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.expedition.ExpeditionNetwork;
import net.mew.repalamod.content.expedition.Expeditions;
import net.mew.repalamod.content.expedition.Rarity;
import net.mew.repalamod.content.furnace.PalafurnaceBlockEntity;
import net.mew.repalamod.content.grinder.GrinderBlockEntity;
import net.mew.repalamod.client.job.JobsScreen;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.content.machine.CobblebreakerBlockEntity;
import net.mew.repalamod.content.machine.CrusherBlockEntity;
import net.mew.repalamod.content.machine.PalamachineBlockEntity;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.quest.Mission;
import net.mew.repalamod.content.expedition.Hall;
import net.mew.repalamod.content.faction.FactionQuests;
import net.mew.repalamod.content.faction.Village;
import net.mew.repalamod.content.pet.PetEntity;
import net.mew.repalamod.content.pet.PetSpecies;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * With "-Drepalamod.screenPhotos=true", opens every machine, filled and at work, photographs it, then the JEI pages, then
 * closes the game. "-Drepalamod.onlyPhotos=chests,jobs" takes only these, after the first one, which builds the stage.
 */
@JeiPlugin
@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class ScreenPhotos implements IModPlugin {
    private static final boolean ACTIVE = Boolean.getBoolean("repalamod.screenPhotos");
    private static final List<String> ONLY = List.of(System.getProperty("repalamod.onlyPhotos", "").split(","));
    private static final List<String> SCREENS = wanted("world", "al_order", "al_order_in", "al_chaos", "al_chaos_in", "al_gear", "al_choice", "al_page", "l7_slide", "l7_wake", "l7_hold", "l7_ceiling", "blocks", "pots", "portals", "tiles", "joinery", "mining", "mining_there", "corrupt_alert", "corrupt_mobs", "corrupt_full", "corrupt_boss", "corrupt_inside", "cauldron", "event_supply", "event_meteor", "event_hill", "event_totem", "event_egg", "anvils", "utility", "chests", "endium_chest", "decor_1", "decor_2", "decor_3", "decor_4", "sanctuary_manelios", "sanctuary_nimbria", "sanctuary_talikus", "sanctuary_vitalys", "runes", "armor", "armor_trims", "armor_sets", "armor_single", "armor_antique", "glider", "legend", "grapple", "web", "bosses", "pets", "grinder", "palafurnace", "cobblebreaker", "palamachine", "crusher", "backpack", "flasks", "advancements", "job_gain", "jobs", "jobs_job", "jobs_levels", "jobs_tokens", "jobs_sources", "large_jobs", "large_palamachine", "large_crusher", "sanctuary0", "sanctuary1", "sanctuary2", "sanctuary3",
            "hub_menu", "hub_job", "hub_shop", "hub_market", "hub_sell", "hub_alone", "hub_join", "hub_found", "hub_faction", "hub_members", "hub_bank", "hub_best", "hub_week", "hub_village", "hub_relations", "hub_land", "hub_clicker", "hub_upgrades", "hub_quests", "hub_ranking", "hub_boards", "hub_trixium", "hub_give", "hub_race", "hub_pass", "hub_guide", "hub_guide2", "hub_guide3", "exp_lobby", "exp_rooms", "exp_boosts", "exp_shop", "exp_result", "exp_lost", "exp_start", "exp_fight", "exp_win", "exp_theme1", "exp_theme2", "exp_theme3", "v5_items", "v5_chunk", "n4_geodes", "n4_totem", "n4_corruption", "n4_purify", "n4_cracker", "n4_crusher", "n4_stable", "n4_sets", "n4_finder", "n4_overlay", "n4_stains", "n4_guard", "n4_hall", "n4_way", "n4_halls", "lucky_idle", "lucky_roll", "lucky_done", "lucky_kinds", "lucky_events", "details", "plan_hold", "plan_set", "grinder_open", "dun_gestures", "dun_powers", "dun_foes", "dun_jars", "dun_chest", "tabs_1", "tabs_2", "curios", "bedrock_off", "bedrock_on", "trees", "l3_blocks", "l3_pads", "l3_bridge", "l3_radio", "l3_antique", "l3_upside", "l3_blur", "l3_patch", "l3_cow", "l3_hint", "mt_wild", "mt_barn", "mt_stable", "mt_home", "mt_bags", "mt_dig", "mt_fly", "cv_plains", "cv_stone", "cv_toxic", "cv_aquatic", "cv_volcanic", "cv_room", "cv_gear", "sap_taps", "sap_tank", "options", "gg_row", "gg_blocks", "gg_profile", "gg_bags", "gg_tree", "gg_tree_top", "gg_choice0", "gg_choice1", "gg_choice2", "gg_rename", "gg_keeper", "gg_food", "gg_book", "gg_box", "gg_box_plan");
    private static final List<String> PAGES = wanted("grinder_structure", "guardian_box_structure", "grinder_craft", "grinder_assembly", "cobblebreaker", "palamachine", "crusher", "cauldron", "portal", "metal_anvil", "palafurnace", "home_finder", "lucky", "info");
    private static final List<RegistryObject<Block>> CHESTS = List.of(ModBlocks.AMETHYST_CHEST, ModBlocks.TITANE_CHEST, ModBlocks.PALADIUM_CHEST, ModBlocks.GREEN_PALADIUM_CHEST, ModBlocks.ENDIUM_CHEST);
    private static final List<RegistryObject<Block>> LUCKY = List.of(ModBlocks.MARCH_LUCKY_BLOCK, ModBlocks.EASTER_LUCKY_BLOCK, ModBlocks.MAY_LUCKY_BLOCK, ModBlocks.JUNE_LUCKY_BLOCK, ModBlocks.JULY_LUCKY_BLOCK,
            ModBlocks.AUGUST_LUCKY_BLOCK, ModBlocks.SEPTEMBER_LUCKY_BLOCK, ModBlocks.HALLOWEEN_LUCKY_BLOCK, ModBlocks.NOVEMBER_LUCKY_BLOCK, ModBlocks.CHRISTMAS_LUCKY_BLOCK,
            ModBlocks.PALADIUM_LUCKY_BLOCK, ModBlocks.FINDIUM_LUCKY_BLOCK, ModBlocks.BLACK_LUCKY_BLOCK, ModBlocks.ENDIUM_LUCKY_BLOCK, ModBlocks.LEGACY_PALADIUM_LUCKY_BLOCK);
    private static final int WAIT = 50;
    private static final RegistryObject<Item> PALADIUM_BLOCK = RegistryObject.create(new ResourceLocation("repalamod", "paladium_block"), ForgeRegistries.ITEMS);

    private static List<String> wanted(String... names) {
        return Stream.of(names).filter(name -> ONLY.get(0).isEmpty() || name.equals("world") || ONLY.contains(name)).toList();
    }

    private static IJeiRuntime jei;
    private static BlockPos ground;
    private static int ticks = -100, hold;
    private static volatile boolean busy;

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(RepalamodMod.MODID, "screen_photos");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jei = runtime;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ACTIVE || event.phase != TickEvent.Phase.END || minecraft.player == null) return;
        if (busy || hold > 0 && hold-- > 0) return;
        if (++ticks < 0) return;
        int index = ticks / WAIT, step = ticks % WAIT;
        if (index < SCREENS.size()) {
            String name = SCREENS.get(index);
            if (step == 0) {
                // the caves are made while the pictures wait
                if (name.startsWith("cv_") || name.startsWith("al_")) {
                    busy = true;
                    hold = name.startsWith("al_") ? 70 : 28;
                }
                onServer(minecraft, player -> {
                    if (MorePhotos.NAMES.contains(name)) MorePhotos.server(player, name);
                    else open(player, name.replace("large_", ""));
                    busy = false;
                });
            }
            if (MorePhotos.NAMES.contains(name)) MorePhotos.client(minecraft, name, step);
            // another window may be in front
            minecraft.options.pauseOnLostFocus = false;
            if (step == 1 && List.of("glider", "web", "n4_stains").contains(name)) minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            if (step == WAIT - 1 && List.of("glider", "web", "n4_stains").contains(name)) minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            if (step == 20 && List.of("blocks", "pots", "portals", "tiles", "joinery", "mining", "mining_there", "corrupt_alert", "corrupt_mobs", "corrupt_full", "corrupt_boss", "corrupt_inside", "cauldron", "event_supply", "event_meteor", "event_hill", "event_totem", "event_egg", "armor", "armor_trims", "armor_sets", "armor_single", "armor_antique", "glider", "grapple", "web", "decor_1", "decor_2", "decor_3", "decor_4", "sanctuary_manelios", "sanctuary_nimbria", "sanctuary_talikus", "sanctuary_vitalys").contains(name)) minecraft.setScreen(null);
            if (step == 20 && name.equals("legend")) minecraft.setScreen(new Tooltips(true));
            if (step == WAIT - 12 && List.of("grapple", "web").contains(name)) minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
            if (step == 20 && name.equals("runes")) minecraft.setScreen(new Tooltips(false));
            if (step == 20 && name.equals("job_gain")) minecraft.setScreen(null);
            if (name.startsWith("hub_")) window(minecraft, name, step);
            if (step == 20 && name.startsWith("exp_")) expedition(minecraft, name);
            if (step == 1) net.mew.repalamod.client.gui.InterfaceSize.set(name.startsWith("large_") ? net.mew.repalamod.client.gui.InterfaceSize.LARGE : net.mew.repalamod.client.gui.InterfaceSize.MEDIUM);
            if (step == 20 && name.equals("large_jobs")) minecraft.setScreen(new JobsScreen());
            if (step == 20 && name.startsWith("jobs")) minecraft.setScreen(switch (name) {
                case "jobs_job" -> new JobsScreen(JobsScreen.View.JOB, Job.HUNTER);
                case "jobs_levels" -> new JobsScreen(JobsScreen.View.LEVELS, Job.MINER);
                case "jobs_sources" -> new JobsScreen(JobsScreen.View.SOURCES, Job.FARMER);
                case "jobs_tokens" -> new net.mew.repalamod.client.job.JobTokensScreen();
                default -> new JobsScreen();
            });
            if (step == 20 && name.equals("advancements")) {
                AdvancementsScreen screen = new AdvancementsScreen(minecraft.player.connection.getAdvancements());
                minecraft.setScreen(screen);
                screen.onSelectedTabChanged(minecraft.player.connection.getAdvancements().getAdvancements().get(RepalamodMod.id("hj")));
            }
            minecraft.getToasts().clear();
            minecraft.gui.getChat().clearMessages(true);
            if (step == WAIT - 2) photo(minecraft, "screen-" + name);
        } else if (index < SCREENS.size() + PAGES.size()) {
            String name = PAGES.get(index - SCREENS.size());
            if (step == 0) show(name);
            if (step == WAIT - 2) photo(minecraft, "jei-" + name);
        } else {
            minecraft.stop();
        }
    }

    /** The windows of the menu. */
    private static void window(Minecraft minecraft, String name, int step) {
        if (step == 20) minecraft.setScreen(switch (name) {
            case "hub_menu" -> new net.mew.repalamod.client.hub.MenuScreen();
            case "hub_job" -> new JobsScreen();
            case "hub_shop" -> new ShopScreen();
            case "hub_market", "hub_sell" -> new MarketScreen();
            case "hub_quests" -> new net.mew.repalamod.client.hub.QuestScreen();
            case "hub_pass" -> new net.mew.repalamod.client.hub.PassScreen();
            case "hub_trixium", "hub_give", "hub_race" -> new net.mew.repalamod.client.hub.TrixiumScreen(name.equals("hub_race"));
            case "hub_ranking", "hub_boards" -> new net.mew.repalamod.client.hub.RankingScreen();
            case "hub_clicker", "hub_upgrades" -> new net.mew.repalamod.client.hub.ClickerScreen();
            case "hub_guide", "hub_guide2", "hub_guide3" -> new net.mew.repalamod.client.hub.GuideScreen();
            default -> new FactionScreen();
        });
        if (step == 34) switch (name) {
            case "hub_job" -> press(minecraft, 420, 236, 164, 110);
            case "hub_boards" -> ((net.mew.repalamod.client.hub.RankingScreen) minecraft.screen).openChoices();
            case "hub_give" -> ((net.mew.repalamod.client.hub.TrixiumScreen) minecraft.screen).openGiving();
            case "hub_shop" -> press(minecraft, 330, 214, 55, 100);
            case "hub_sell" -> press(minecraft, 330, 214, 94, 52);
            case "hub_guide2" -> press(minecraft, 330, 214, 73, 42 + 17 * 7 + 5);
            case "hub_guide3" -> press(minecraft, 330, 214, 73, 42 + 17 * 5 + 5);
            case "hub_faction", "hub_members", "hub_bank", "hub_best", "hub_week", "hub_village", "hub_relations", "hub_land" -> press(minecraft, 420, 236, 40, 46 + 22 * FACTION.indexOf(name));
            case "hub_join" -> press(minecraft, 420, 236, 110, 165);
            case "hub_found" -> press(minecraft, 420, 236, 300, 165);
            default -> {}
        }
        if (step >= 36 && step < 47 && step % 2 == 0 && name.equals("hub_clicker")) press(minecraft, 480, 270, 20 + step, 190 - step);
        if (step == 34 && name.equals("hub_upgrades")) press(minecraft, 480, 270, 327, 242);
    }

    /** A click at this place of a window of this size, which is made smaller when it does not fit. */
    private static void press(Minecraft minecraft, int w, int h, int x, int y) {
        float width = minecraft.screen.width, height = minecraft.screen.height, fit = Math.min(1, Math.min(width / (w + 6), height / (h + 4)));
        minecraft.screen.mouseClicked((Math.round((width / fit - w) / 2) + x) * fit, (Math.max(0, Math.round((height / fit - h) / 2)) + y) * fit, 0);
    }

    /** The screens filled with what the server could send. */
    private static void expedition(Minecraft minecraft, String name) {
        var cards = List.of(new ExpeditionNetwork.Card(Rarity.COMMON, new ItemStack(ModItems.TITANE_INGOT.get(), 5)), new ExpeditionNetwork.Card(Rarity.RARE, new ItemStack(ModItems.PALADIUM_INGOT.get(), 3)),
                new ExpeditionNetwork.Card(Rarity.LEGENDARY, new ItemStack(ModItems.ENDIUM_HEART.get())), new ExpeditionNetwork.Card(Rarity.EPIC, new ItemStack(ModItems.ENDIUM_FRAGMENT.get(), 2)), new ExpeditionNetwork.Card(Rarity.COMMON, new ItemStack(Items.GOLD_INGOT, 8)));
        switch (name) {
            case "exp_lobby" -> minecraft.setScreen(new ExpeditionLobbyScreen(new ExpeditionNetwork.Lobby(ground, List.of("Mewcat", "Alex", "Steve"), new int[] {3, 1, 2}, 0, 1, 2, false, new int[] {-1, -1, -1, -1, 5, 3, -1, -1, 2, -1, -1, -1, -1, -1, -1, -1})));
            case "exp_rooms" -> minecraft.setScreen(new ExpeditionCardsScreen(new ExpeditionNetwork.Offer(ExpeditionNetwork.OfferKind.ROOMS, new int[] {1, 2, 4}, new int[0], 12)));
            case "exp_boosts" -> minecraft.setScreen(new ExpeditionCardsScreen(new ExpeditionNetwork.Offer(ExpeditionNetwork.OfferKind.BOOSTS, new int[] {0, 7, 10}, new int[0], 12)));
            case "exp_shop" -> minecraft.setScreen(new ExpeditionCardsScreen(new ExpeditionNetwork.Offer(ExpeditionNetwork.OfferKind.SHOP, new int[] {0, 1, 2}, new int[] {8, 18, 25}, 19)));
            case "exp_result" -> {
                var screen = new ExpeditionResultScreen(new ExpeditionNetwork.Result(false, true, 4, 412, 91, cards));
                minecraft.setScreen(screen);
                for (int i = 0; i < 4; i++) for (int x = 0; x < minecraft.getWindow().getGuiScaledWidth(); x += 90) if (x < minecraft.getWindow().getGuiScaledWidth() * 0.7) screen.mouseClicked(x, minecraft.getWindow().getGuiScaledHeight() / 2 + 20, 0);
            }
            case "exp_lost" -> minecraft.setScreen(new ExpeditionResultScreen(new ExpeditionNetwork.Result(false, false, 0, 188, 35, List.of())));
            default -> minecraft.setScreen(null);
        }
    }

    private static void hub(ServerPlayer player, String name) {
        Economy economy = Economy.of(player.server);
        Factions factions = Factions.of(player.server);
        if (name.equals("hub_quests")) {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (var kind : net.mew.repalamod.content.quest.Mission.values()) for (int i = 0; i < 9; i++) net.mew.repalamod.content.quest.Quests.count(player, kind);
            for (int i = 0; i < 24; i++) for (var block : List.of(Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.COAL_ORE, Blocks.REDSTONE_ORE, Blocks.DIAMOND_ORE, Blocks.LAPIS_ORE, ModBlocks.TITANE_ORE.get(), ModBlocks.PALADIUM_ORE.get(), ModBlocks.AMETHYST_ORE.get())) net.mew.repalamod.content.quest.Quests.count(player, block.defaultBlockState());
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            return;
        }
        if (List.of("hub_trixium", "hub_give", "hub_race").contains(name)) {
            var tag = new net.minecraft.nbt.CompoundTag();
            var list = new net.minecraft.nbt.ListTag();
            String[] names = {"Miner", "Farmer", "Hunter", "Alchemist", "Builder", "Raider", "Trader", "Steve", "Alex", "Ari", "Efe", "Kai", "Makena", "Noor", "Sunny", "Zuri"};
            for (int i = 0; i <= names.length; i++) {
                var score = new net.minecraft.nbt.CompoundTag();
                score.putUUID("Player", i == names.length ? player.getUUID() : java.util.UUID.randomUUID());
                score.putString("Name", i == names.length ? player.getGameProfile().getName() : names[i]);
                score.putLong("Amount", i == names.length ? 1180 : 41_300 / (i + 1) - 37 * i);
                score.putInt("Claimed", i == names.length ? 7 : 0);
                list.add(score);
            }
            tag.put("Players", list);
            player.server.overworld().getDataStorage().set("repalamod_trixium", net.mew.repalamod.content.quest.Trixium.load(tag));
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(ModItems.TRIXIUM.get(), 64));
            player.getInventory().add(new ItemStack(ModItems.TRIXIUM.get(), 23));
            player.getInventory().add(new ItemStack(ModBlocks.TRIXIUM_BLOCK.get(), 12));
            return;
        }
        if (name.equals("hub_ranking") || name.equals("hub_boards")) {
            var tag = new net.minecraft.nbt.CompoundTag();
            var list = new net.minecraft.nbt.ListTag();
            String[] names = {"Miner", "Farmer", "Hunter", "Alchemist", "Builder", "Raider", "Trader"};
            for (int i = 0; i < names.length; i++) {
                var score = new net.minecraft.nbt.CompoundTag();
                score.putUUID("Player", java.util.UUID.randomUUID());
                score.putString("Name", names[i]);
                score.putInt("Levels", 71 - i * i);
                list.add(score);
            }
            var own = new net.minecraft.nbt.CompoundTag();
            own.putUUID("Player", player.getUUID());
            own.putString("Name", player.getGameProfile().getName());
            own.putInt("Levels", 58);
            list.add(own);
            tag.put("Players", list);
            player.server.overworld().getDataStorage().set("repalamod_ranking", net.mew.repalamod.content.quest.Ranking.load(tag));
            return;
        }
        if (name.equals("hub_pass")) {
            var pass = net.mew.repalamod.content.quest.SeasonPass.of(player.server);
            net.mew.repalamod.content.quest.SeasonPass.earn(player, 9 * 80);
            pass.answer(player, new net.mew.repalamod.content.hub.Hub.Ask(net.mew.repalamod.content.hub.Hub.Page.PASS, net.mew.repalamod.content.hub.Hub.Action.TAKE, "", 0, 0));
            net.mew.repalamod.content.quest.SeasonPass.earn(player, 4 * 80 + 47);
            return;
        }
        if (List.of("hub_clicker", "hub_upgrades").contains(name)) {
            var tag = new net.minecraft.nbt.CompoundTag();
            var clicker = net.mew.repalamod.content.clicker.Clicker.of(player.server);
            clicker.answer(player, new net.mew.repalamod.content.hub.Hub.Ask(net.mew.repalamod.content.hub.Hub.Page.CLICKER, net.mew.repalamod.content.hub.Hub.Action.SHOW, "", 0, 0));
            var game = clicker.save(tag).getList("Games", 10).getCompound(0);
            game.putDouble("Nuggets", 3_456_789);
            game.putIntArray("Owned", new int[] {26, 18, 15, 11, 7, 3, 0, 0});
            game.putInt("Glove", 6);
            game.putDouble("All", 34_567_890);
            player.server.overworld().getDataStorage().set("repalamod_clicker", net.mew.repalamod.content.clicker.Clicker.load(tag));
            return;
        }
        if (name.equals("hub_shop")) {
            economy.change(player, 12_480 - economy.money(player));
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIAMOND, 21));
        }
        if (List.of("hub_market", "hub_sell").contains(name)) {
            if (economy.listings(player, false, Economy.Order.RECENT).isEmpty()) {
                int i = 0;
                for (ItemStack stack : List.of(new ItemStack(ModItems.PALADIUM_SWORD.get()), new ItemStack(ModItems.ENDIUM_NUGGET.get(), 3), new ItemStack(Items.OBSIDIAN, 64), new ItemStack(ModItems.GOD_PICKAXE.get()), new ItemStack(Items.GOLDEN_APPLE, 12), new ItemStack(ModItems.EPIC_RUNE.get()))) {
                    ServerPlayer seller = i % 3 == 2 ? player : other(player, i % 2 == 0 ? "Alex" : "Steve");
                    seller.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    economy.list(seller, List.of(4500L, 9000L, 1200L, 250000L, 9600L, 7000L).get(i++));
                }
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_INGOT.get(), 16));
        }
        if (name.equals("hub_join")) for (String rival : List.of("Nether", "Aether", "Loutres")) {
            ServerPlayer leader = other(player, Map.of("Nether", "Herobrine", "Aether", "jeb_", "Loutres", "Notch").get(rival));
            factions.create(leader, rival);
            if (rival.equals("Aether")) factions.invite(leader, player);
        }
        if (FACTION.contains(name) && factions.of(player) == null) {
            Faction.Claim here = Faction.Claim.of(player.level(), player.blockPosition());
            ServerPlayer rival = other(player, "Herobrine"), friend = other(player, "Alex"), second = other(player, "Steve");
            factions.create(player, "Mewcats");
            for (ServerPlayer each : List.of(friend, second)) {
                factions.invite(player, each);
                factions.join(each, "Mewcats");
            }
            factions.rank(player, "Alex", Faction.Rank.OFFICER);
            if (factions.byName("Nether") == null) factions.create(rival, "Nether");
            for (int i = 0; i < 9; i++) factions.claim(player, here.offset(i % 3 - 1, i / 3 - 1));
            factions.apply(other(player, "Dinnerbone"), "Mewcats");
            economy.change(player, 90_000);
            for (int i = 0; i < 24; i++) Factions.earn(player, 50);
            for (long amount : new long[] {25_000, 12_500, -3_000, 800}) factions.bank(player, amount);
            factions.bank(friend, 400);
            for (Village building : List.of(Village.HOUSES, Village.WATCHTOWER, Village.WATCHTOWER, Village.MARKET)) factions.build(player, building);
            for (int i = 0; i < 90; i++) for (Mission kind : Mission.values()) FactionQuests.count(player, kind);
            for (int i = 0; i < 6; i++) factions.claim(rival, here.offset(4 + i % 2, -4 + i / 2));
        }
    }

    private static final List<String> FACTION = List.of("hub_faction", "hub_members", "hub_bank", "hub_best", "hub_week", "hub_village", "hub_relations", "hub_land");

    private static ServerPlayer other(ServerPlayer player, String name) {
        return new ServerPlayer(player.server, player.serverLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(name.getBytes()), name));
    }

    private static void show(String name) {
        if (name.equals("info")) {
            jei.getRecipesGui().show(jei.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.TALIKUS_KEY.get())));
            return;
        }
        RecipeType<?> type = jei.getRecipeManager().getRecipeType(new ResourceLocation(RepalamodMod.MODID, name)).orElseThrow();
        jei.getRecipesGui().showTypes(List.of(type));
    }

    private static void onServer(Minecraft minecraft, java.util.function.Consumer<ServerPlayer> action) {
        minecraft.getSingleplayerServer().execute(() -> action.accept(minecraft.getSingleplayerServer().getPlayerList().getPlayers().get(0)));
    }

    private static void photo(Minecraft minecraft, String name) {
        Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), message -> {});
    }

    private static void open(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        player.closeContainer();
        if (name.equals("world")) {
            build(level, player);
            return;
        }
        if (name.equals("pots")) {
            BlockPos corner = ground.offset(-140, 0, 0);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-6, -1, -8), corner.offset(14, 6, 6))) level.setBlockAndUpdate(pos, (pos.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
            int i = 0;
            for (var pot : ModBlocks.POTTED.values()) {
                BlockPos pos = corner.offset(8 - i % 9, i / 9, i / 9);
                level.setBlockAndUpdate(pos.below(), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(pos, pot.get().defaultBlockState());
                i++;
            }
            player.teleportTo(level, corner.getX() + 4.5, corner.getY() + 1, corner.getZ() - 3.5, 0, 22);
            return;
        }
        if (name.startsWith("armor")) {
            BlockPos corner = ground.offset(-80, 0, 0);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-9, -1, -12), corner.offset(11, 5, 5))) {
                level.setBlockAndUpdate(pos, (pos.getY() < corner.getY() || pos.getZ() > corner.getZ() + 1 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
            }
            List<List<RegistryObject<Item>>> sets = !name.equals("armor") && !name.equals("armor_trims") ? null : List.of(
                    List.of(ModItems.AMETHYST_ARMOR_HELMET, ModItems.AMETHYST_ARMOR_CHESTPLATE, ModItems.AMETHYST_ARMOR_LEGGINGS, ModItems.AMETHYST_ARMOR_BOOTS, ModItems.AMETHYST_SWORD),
                    List.of(ModItems.TITANE_ARMOR_HELMET, ModItems.TITANE_ARMOR_CHESTPLATE, ModItems.TITANE_ARMOR_LEGGINGS, ModItems.TITANE_ARMOR_BOOTS, ModItems.TITANE_HAMMER),
                    List.of(ModItems.PALADIUM_HELMET, ModItems.PALADIUM_CHESTPLATE, ModItems.PALADIUM_LEGGINGS, ModItems.PALADIUM_BOOTS, ModItems.PALADIUM_BROADSWORD),
                    List.of(ModItems.GREEN_PALADIUM_HELMET, ModItems.GREEN_PALADIUM_CHESTPLATE, ModItems.GREEN_PALADIUM_LEGGINGS, ModItems.GREEN_PALADIUM_BOOTS, ModItems.GREEN_PALADIUM_AXE),
                    List.of(ModItems.ENDIUM_HELMET, ModItems.ENDIUM_CHESTPLATE, ModItems.ENDIUM_LEGGINGS, ModItems.ENDIUM_BOOTS, ModItems.ENDIUM_SWORD),
                    List.of(ModItems.SYMBIOTIC_ARMOR_HELMET, ModItems.SYMBIOTIC_ARMOR_CHESTPLATE, ModItems.SYMBIOTIC_ARMOR_LEGGINGS, ModItems.SYMBIOTIC_ARMOR_BOOTS, ModItems.CORRUPTED_SWORD));
            if (name.equals("armor_sets")) sets = List.of(
                    List.of(ModItems.INVOKER_HELMET, ModItems.INVOKER_CHESTPLATE, ModItems.INVOKER_LEGGINGS, ModItems.INVOKER_BOOTS, ModItems.INVOKER_STONE),
                    List.of(ModItems.MIXED_ENDIUM_HELMET, ModItems.MIXED_ENDIUM_CHESTPLATE, ModItems.MIXED_ENDIUM_LEGGINGS, ModItems.MIXED_ENDIUM_BOOTS, ModItems.ENDIUM_SWORD),
                    List.of(ModItems.CHRISTMAS_HELMET, ModItems.CHRISTMAS_CHESTPLATE, ModItems.CHRISTMAS_LEGGINGS, ModItems.CHRISTMAS_BOOTS, ModItems.CANDY),
                    List.of(ModItems.TOURNAMENT_BLUE_HELMET, ModItems.TOURNAMENT_BLUE_CHESTPLATE, ModItems.TOURNAMENT_BLUE_LEGGINGS, ModItems.TOURNAMENT_BLUE_BOOTS, ModItems.TOURNAMENT_BLUE_SWORD),
                    List.of(ModItems.TOURNAMENT_RED_HELMET, ModItems.TOURNAMENT_RED_CHESTPLATE, ModItems.TOURNAMENT_RED_LEGGINGS, ModItems.TOURNAMENT_RED_BOOTS, ModItems.TOURNAMENT_RED_SWORD));
            if (name.equals("armor_antique")) sets = List.of(
                    List.of(ModItems.ANTIQUE_HELMET, ModItems.ANTIQUE_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS, ModItems.ENDIUM_SWORD),
                    List.of(ModItems.ENDIUM_HELMET, ModItems.ANTIQUE_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS, ModItems.ENDIUM_SWORD),
                    List.of(ModItems.ANTIQUE_HELMET, ModItems.ENDIUM_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS, ModItems.ENDIUM_SWORD),
                    List.of(ModItems.ANTIQUE_HELMET, ModItems.ANTIQUE_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS, ModItems.ENDIUM_SWORD));
            if (name.equals("armor_single")) sets = List.of(
                    List.of(ModItems.SCUBA_HELMET, ModItems.JUMP_CHEST, ModItems.TRAVEL_LEGGINGS, ModItems.TRAVEL_BOOTS, ModItems.WING),
                    List.of(ModItems.SLIMY_HELMET, ModItems.SLIMY_HELMET, ModItems.TRAVEL_LEGGINGS, ModItems.ROLLER_SKATES, ModItems.WING),
                    List.of(ModItems.CAVE_HELMET, ModItems.JETPACK, ModItems.TRAVEL_LEGGINGS, ModItems.WEIGHTED_BOOTS, ModItems.PALADIUM_HAMMER),
                    List.of(ModItems.CAVE_HELMET, ModItems.JETPACK, ModItems.TITANE_ARMOR_LEGGINGS, ModItems.ROLLER_SKATES, ModItems.PALADIUM_HAMMER));
            var slots = List.of(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, new net.minecraft.world.phys.AABB(corner).inflate(20)).forEach(net.minecraft.world.entity.Entity::discard);
            for (int i = 0; i < sets.size(); i++) {
                boolean back = (name.equals("armor_single") || name.equals("armor_antique")) && i == 3;
                var wearer = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                wearer.setNoAi(true);
                wearer.setPersistenceRequired();
                wearer.moveTo(corner.getX() + 4.5 - i * 1.7, corner.getY(), corner.getZ() - 1, back ? 20 : 180, 0);
                wearer.setYHeadRot(back ? 20 : 180);
                wearer.yBodyRot = back ? 20 : 180;
                for (int j = 0; j < 5; j++) wearer.setItemSlot(slots.get(j), of(sets.get(i).get(j), 1));
                if (name.equals("armor_trims")) {
                    var ingots = List.of(ModItems.PALADIUM_INGOT, ModItems.ENDIUM_INGOT, ModItems.GREEN_PALADIUM_INGOT, ModItems.AMETHYST_INGOT, ModItems.TITANE_INGOT, ModItems.PALADIUM_INGOT);
                    var patterns = List.of(net.minecraft.world.item.Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, net.minecraft.world.item.Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, net.minecraft.world.item.Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE);
                    var access = level.registryAccess();
                    var trim = new net.minecraft.world.item.armortrim.ArmorTrim(net.minecraft.world.item.armortrim.TrimMaterials.getFromIngredient(access, of(ingots.get(i), 1)).orElseThrow(),
                            net.minecraft.world.item.armortrim.TrimPatterns.getFromTemplate(access, new ItemStack(patterns.get(i % 3))).orElseThrow());
                    for (int j = 0; j < 4; j++) net.minecraft.world.item.armortrim.ArmorTrim.setTrim(access, wearer.getItemBySlot(slots.get(j)), trim);
                }
                level.addFreshEntity(wearer);
            }
            player.getInventory().clearContent();
            level.setDayTime(6000);
            player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 1.2, corner.getZ() - 6.5, 0, 12);
            return;
        }
        if (name.equals("legend")) return;
        if (name.startsWith("hub_")) {
            hub(player, name);
            return;
        }
        if (name.startsWith("exp_")) {
            if (name.equals("exp_start") || name.startsWith("exp_theme") || name.equals("exp_win")) {
                BossKind kind = name.equals("exp_theme1") || name.equals("exp_win") ? BossKind.TALIKUS : name.equals("exp_theme2") ? BossKind.VITALYS : name.equals("exp_theme3") ? BossKind.MANELIOS : BossKind.NIMBRIA;
                var hall = new Hall(new BlockPos(ground.getX() + 90, 215, ground.getZ() + 60 * kind.ordinal()), kind, kind == BossKind.MANELIOS ? 1 : kind == BossKind.NIMBRIA ? 2 : 3);
                hall.build(level);
                player.getInventory().clearContent();
                player.addItem(new ItemStack(ModItems.INVOKER_STONE.get()));
                player.addItem(new ItemStack(ModItems.DUNGEON_LEATHER_BACKPACK.get()));
                player.teleportTo(level, hall.floor().getX() + 0.5, hall.floor().getY() + 1, hall.floor().getZ() + hall.half() - 3, 180, 0);
                var run = Expeditions.start(List.of(player), level, net.mew.repalamod.content.expedition.Site.of(hall.floor(), kind, hall.size(), 1), hall.size());
                if (name.equals("exp_win")) net.mew.repalamod.content.expedition.DungeonPhotos.win(player, run);
            }
            return;
        }
        if (name.equals("blocks")) {
            BlockPos corner = ground.offset(-60, 0, 60);
            level.getChunk(corner);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-12, -1, -14), corner.offset(12, 8, 3))) level.setBlock(pos, (pos.getY() < corner.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
            var row = List.of(ModBlocks.SAFE, ModBlocks.MEGASAFE, ModBlocks.ULTRASAFE, ModBlocks.PALADIUM_HOPPER, ModBlocks.REDSTONE_OBSIDIAN, ModBlocks.UNSTABLE_ORE, ModBlocks.DEEPSLATE_FINDIUM_ORE);
            for (int i = 0; i < row.size(); i++) level.setBlock(corner.offset(6 - 2 * i, 0, 0), row.get(i).get().defaultBlockState(), 2);
            level.setBlock(corner.offset(-2, 1, 0), ModBlocks.REDSTONE_OBSIDIAN.get().defaultBlockState().setValue(net.mew.repalamod.content.block.RedstoneObsidianBlock.POWERED, true), 2);
            var plants = List.of(ModBlocks.MAPLE_SAPLING, ModBlocks.JACARANDA_SAPLING, ModBlocks.JUDEECERCIS_SAPLING, ModBlocks.WATER_BIRCH_SAPLING, ModBlocks.CLOVER, ModBlocks.XP_BUSH);
            for (int i = 0; i < plants.size(); i++) level.setBlock(corner.offset(6 - 2 * i, 0, -3), plants.get(i).get().defaultBlockState(), 2);
            level.setBlock(corner.offset(-6, 0, -3), ModBlocks.XP_BUSH.get().defaultBlockState().setValue(net.mew.repalamod.content.block.XpBushBlock.AGE, 3), 2);
            player.getInventory().clearContent();
            var held = List.of(ModItems.AMETHYST_COMPASS, ModItems.TITANE_COMPASS, ModItems.PALADIUM_COMPASS, ModItems.ENDIUM_COMPASS, ModItems.PORTAL_KEY);
            for (int i = 0; i < held.size(); i++) player.getInventory().setItem(i, new ItemStack(held.get(i).get()));
            player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 2.4, corner.getZ() - 9, 0, 20);
            return;
        }
        if (name.equals("portals")) {
            BlockPos corner = ground.offset(-60, 0, 90);
            level.getChunk(corner);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-16, -1, -14), corner.offset(16, 10, 3))) level.setBlock(pos, (pos.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
            for (var metal : net.mew.repalamod.content.portal.PortalMetal.values()) {
                var frame = new net.mew.repalamod.content.portal.PortalFrame(corner.offset(9 - 6 * metal.ordinal(), 1, 0), Direction.Axis.X, metal);
                frame.build(level);
                frame.light(level);
            }
            player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 3, corner.getZ() - 12, 0, 8);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            return;
        }
        if (name.startsWith("corrupt_")) {
            net.mew.repalamod.content.corruption.CorruptionPhotos.show(player, ground, name.substring(8));
            return;
        }
        if (name.equals("mining_there")) return;
        if (name.equals("mining")) {
            ServerLevel mine = level.getServer().getLevel(net.mew.repalamod.content.mining.MiningWorld.KEY);
            BlockPos gate = ground.offset(3, 0, 3);
            level.setBlock(gate, ModBlocks.MINING_GATE.get().defaultBlockState(), 2);
            level.getBlockState(gate).use(level, player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(gate.getCenter(), Direction.UP, gate, false));
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(mine, player.getX() + 1.5, player.getY() + 2.5, player.getZ() - 7.5, 12, 25);
            return;
        }
        if (name.equals("anvils")) {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            BlockPos at = ground.offset(-20, 0, 40);
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 5, 4))) level.setBlock(pos, (pos.getY() < at.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
            for (int i = 0; i < 3; i++) level.setBlock(at.offset(2 - i * 2, 0, 1), List.of(ModBlocks.AMETHYST_ANVIL, ModBlocks.TITANE_ANVIL, ModBlocks.PALADIUM_ANVIL).get(i).get().defaultBlockState().setValue(net.minecraft.world.level.block.AnvilBlock.FACING, i == 1 ? Direction.NORTH : Direction.EAST), 2);
            player.teleportTo(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() - 2.5, 0, 25);
            return;
        }
        if (name.startsWith("event_")) {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            BlockPos at = ground.offset(-70, 0, -40);
            net.mew.repalamod.content.event.EventPhotos.show(level, at, name.substring(6));
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(level, at.getX() + 0.5, at.getY() + (name.endsWith("meteor") ? 4 : 1), at.getZ() - (name.endsWith("meteor") ? 8.5 : 4.5), 0, name.endsWith("meteor") ? 25 : 14);
            return;
        }
        if (name.equals("cauldron")) {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            BlockPos at = ground.offset(-20, 0, 72);
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, -2, -6), at.offset(8, 7, 6))) level.setBlock(pos, (pos.getY() < at.getY() ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.AIR).defaultBlockState(), 2);
            for (int i = 0; i < 2; i++) {
                BlockPos core = at.offset(3 - 5 * i, 0, 1);
                level.setBlock(core.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
                level.setBlock(core, ModBlocks.CAULDRON_CORE.get().defaultBlockState(), 2);
                for (Direction side : Direction.Plane.HORIZONTAL) level.setBlock(core.relative(side), ModBlocks.CAULDRON_CASING.get().defaultBlockState(), 2);
                level.setBlock(core.south().above(), (i == 0 ? ModBlocks.AMETHYST_TANK : ModBlocks.GOLDEN_TANK).get().defaultBlockState(), 2);
                ((net.mew.repalamod.content.machine.TankBlockEntity) level.getBlockEntity(core.south().above())).tank().fill(new net.minecraftforge.fluids.FluidStack(i == 0 ? net.minecraft.world.level.material.Fluids.WATER : net.mew.repalamod.registry.ModFluids.ANGELIC_WATER.get(), i == 0 ? 6000 : 1000000), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                var hit = new BlockHitResult(core.getCenter(), Direction.UP, core, false);
                for (Block flower : List.of(i == 0 ? ModBlocks.SAUGE.get() : ModBlocks.MINT_FLOWER.get(), ModBlocks.LUCKY_FLOWER.get(), ModBlocks.PALADIUM_FLOWER.get())) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(flower));
                    level.getBlockState(core).use(level, player, InteractionHand.MAIN_HAND, hit);
                }
            }
            List<RegistryObject<Block>> tanks = List.of(ModBlocks.TITANE_TANK, ModBlocks.PALADIUM_TANK, ModBlocks.AMETHYST_TANK);
            for (int i = 0; i < 3; i++) {
                level.setBlock(at.offset(-5, i, 3), tanks.get(i).get().defaultBlockState(), 2);
                ((net.mew.repalamod.content.machine.TankBlockEntity) level.getBlockEntity(at.offset(-5, i, 3))).tank().fill(new net.minecraftforge.fluids.FluidStack(i == 1 ? net.minecraft.world.level.material.Fluids.LAVA : net.mew.repalamod.registry.ModFluids.SULFURIC_WATER.get(), 5000 * (i + 1)), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            }
            List<Block> row = List.of(ModBlocks.BROKEN_SPAWNER.get(), ModBlocks.LEGACY_PALADIUM_LUCKY_BLOCK.get(), net.mew.repalamod.registry.DecorBlocks.all().get("legacy_paladium").get(), net.mew.repalamod.registry.DecorBlocks.all().get("legacy_green_paladium").get(), net.mew.repalamod.registry.DecorBlocks.all().get("legacy_endium").get());
            for (int i = 0; i < row.size(); i++) level.setBlock(at.offset(6 - 2 * i, 0, 4), row.get(i).defaultBlockState(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.VOLLEY_BALL.get()));
            player.teleportTo(level, at.getX() + 0.5, at.getY() + 1.6, at.getZ() - 4.5, 0, 20);
            return;
        }
        if (name.equals("utility")) {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            BlockPos at = ground.offset(-20, 0, 52);
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-6, -1, -5), at.offset(6, 5, 4))) level.setBlock(pos, (pos.getY() < at.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
            level.setBlock(at.offset(-1, 0, 0), ModBlocks.ELEVATOR.get().defaultBlockState(), 2);
            level.setBlock(at.offset(-3, 0, 0), ModBlocks.HOME_FINDER.get().defaultBlockState(), 2);
            level.setBlock(at.offset(-4, 0, 0), ModBlocks.HOME_FINDER.get().defaultBlockState().setValue(net.mew.repalamod.content.finder.HomeFinderBlock.MODE, net.mew.repalamod.content.finder.HomeFinderBlock.Mode.PROTECTION), 2);
            for (int x = 3; x <= 5; x++) { level.setBlock(at.offset(x, -1, -1), ModBlocks.FERTILE_SOIL.get().defaultBlockState(), 2); if (x > 3) level.setBlock(at.offset(x, 0, -1), Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 3 * x - 8), 2); }
            player.teleportTo(level, at.getX() + 0.5, at.getY() + 0.3, at.getZ() - 3.2, 0, 8);
            return;
        }
        if (name.equals("joinery")) {
            BlockPos corner = ground.offset(-60, 0, 170);
            level.getChunk(corner);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-10, -1, -8), corner.offset(10, 6, 6))) level.setBlock(pos, (pos.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-9, -1, -5), corner.offset(9, -1, -3))) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            for (int i = 0; i < ModBlocks.JOINERY.size(); i++) {
                var wood = ModBlocks.JOINERY.get(i);
                BlockPos at = corner.offset(8 - i * 3, 0, 2);
                for (int x = -1; x <= 1; x++) for (int y = 0; y < 4; y++) level.setBlock(at.offset(x, y, 0), net.mew.repalamod.material.WoodSet.all().stream().filter(set -> set.name().equals(wood.name())).findFirst().orElseThrow().planks().get().defaultBlockState(), 2);
                var door = wood.door().get().defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
                level.setBlock(at, door, 2);
                level.setBlock(at.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
                level.setBlock(at.offset(-1, 2, 0), wood.trapdoor().get().defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true).setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.NORTH), 2);
                level.setBlock(at.offset(0, 2, -1), wood.wallSign().get().defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, Direction.NORTH), 2);
                level.setBlock(at.offset(1, 0, -1), wood.sign().get().defaultBlockState().setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, 8), 2);
                // hung from a beam in front of the wall
                level.setBlock(at.offset(-1, 4, -1), Blocks.STRIPPED_OAK_LOG.defaultBlockState(), 2);
                level.setBlock(at.offset(-1, 3, -1), wood.hangingSign().get().defaultBlockState().setValue(net.minecraft.world.level.block.CeilingHangingSignBlock.ROTATION, 8), 2);
                for (BlockPos pos : List.of(at.offset(0, 2, -1), at.offset(1, 0, -1), at.offset(-1, 3, -1))) if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) sign.setText(sign.getFrontText().setMessage(1, net.minecraft.network.chat.Component.literal("Paladium")), true);
                net.minecraft.world.entity.vehicle.Boat boat = i % 2 == 0 ? ModEntities.CHEST_BOAT.get().create(level) : ModEntities.BOAT.get().create(level);
                var tag = boat.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                tag.putString("Wood", wood.name());
                boat.load(tag);
                boat.moveTo(at.getX() + 0.5, corner.getY(), corner.getZ() - 3.5, 150, 0);
                player.getInventory().setItem(i, new ItemStack(i < 3 ? wood.hangingSign().get() : wood.door().get()));
                level.addFreshEntity(boat);
            }
            ItemStack trimmed = new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);
            var registries = level.registryAccess();
            net.minecraft.world.item.armortrim.ArmorTrim.setTrim(registries, trimmed, new net.minecraft.world.item.armortrim.ArmorTrim(
                    registries.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_MATERIAL, new net.minecraft.resources.ResourceLocation("repalamod", "paladium"))),
                    registries.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN).getHolderOrThrow(net.minecraft.world.item.armortrim.TrimPatterns.SENTRY)));
            player.getInventory().setItem(6, trimmed);
            player.getInventory().setItem(7, new ItemStack(net.mew.repalamod.registry.ModItems.ELEPHANT_EGG.get()));
            player.getInventory().setItem(8, new ItemStack(net.mew.repalamod.registry.ModBlocks.COMMON_GEODE.get()));
            player.getInventory().selected = 8;
            player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 2.5, corner.getZ() - 10, 0, 14);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            return;
        }
        if (name.equals("tiles")) {
            // every big picture laid as a player would, four blocks each, then the rugs and carpets
            BlockPos corner = ground.offset(-60, 0, 130);
            level.getChunk(corner);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-14, -1, -14), corner.offset(14, 10, 14))) level.setBlock(pos, (pos.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
            int n = 0;
            for (var entry : net.mew.repalamod.registry.DecorBlocks.all().entrySet()) {
                var block = entry.getValue().get();
                boolean tile = block instanceof net.mew.repalamod.content.decor.TileBlock, flat = entry.getKey().contains("carpet") || block instanceof net.mew.repalamod.content.decor.RugBlock || block instanceof net.mew.repalamod.content.decor.TileCarpetBlock;
                if (!tile && !flat || n >= 40) continue;
                BlockPos at = corner.offset(11 - n % 8 * 3, flat ? 0 : -1, 6 - n / 8 * 3);
                for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(1, 0, 1))) {
                    var context = new net.minecraft.world.item.context.BlockPlaceContext(level, player, InteractionHand.MAIN_HAND, new ItemStack(block), new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos, false));
                    var state = block.getStateForPlacement(context);
                    level.setBlock(pos, state == null ? block.defaultBlockState() : state, 3);
                }
                n++;
            }
            player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 9, corner.getZ() - 11, 0, 45);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            return;
        }
        if (name.startsWith("decor_")) {
            // a wall of full blocks, four screens of it
            int page = name.charAt(6) - '1';
            BlockPos corner = ground.offset(0, 0, 90 + 30 * page);
            List<net.minecraft.world.level.block.Block> all = net.mew.repalamod.registry.DecorBlocks.all().entrySet().stream()
                    .filter(entry -> !entry.getKey().matches(".*(_slab|_stairs|_wall|carpet.*)") || entry.getKey().equals("bone_wall")).map(entry -> entry.getValue().get()).toList();
            level.getChunk(corner);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-22, -1, -14), corner.offset(22, 14, 2))) level.setBlock(pos, (pos.getY() < corner.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
            for (int i = 0; i < 60 && page * 60 + i < all.size(); i++) {
                int x = 11 - (i % 12) * 2, y = (4 - i / 12) * 2;
                for (BlockPos pos : BlockPos.betweenClosed(corner.offset(x, y, 0), corner.offset(x + 1, y + 1, 0))) {
                    var state = all.get(page * 60 + i).defaultBlockState();
                    if (state.getBlock() instanceof net.mew.repalamod.content.decor.TileBlock) {
                        // seen on a wall: the picture is laid flat in the game
                        state = (net.minecraft.world.level.block.state.BlockState) state.setValue((net.minecraft.world.level.block.state.properties.IntegerProperty) state.getProperties().iterator().next(), (x + 1 - (pos.getX() - corner.getX())) + 2 * (y + 1 - (pos.getY() - corner.getY())));
                    }
                    level.setBlock(pos, state, 2);
                }
            }
            player.getInventory().clearContent();
            player.teleportTo(level, corner.getX() + 1, corner.getY() + 3.4, corner.getZ() - 9.5, 0, 0);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            return;
        }
        if (name.startsWith("sanctuary_")) {
            var kind = net.mew.repalamod.content.boss.BossKind.valueOf(name.substring(10).toUpperCase(java.util.Locale.ROOT));
            BlockPos floor = new BlockPos(ground.getX() + 60, 215, ground.getZ() - 60 * kind.ordinal());
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunk((floor.getX() >> 4) + x, (floor.getZ() >> 4) + z);
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-30, -2, -30), floor.offset(30, -1, 30))) level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-26, 0, -26), floor.offset(26, 22, 26))) if (!level.isEmptyBlock(pos)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            int size = kind == BossKind.MANELIOS ? 1 : kind == BossKind.NIMBRIA ? 2 : kind == BossKind.TALIKUS ? 3 : 4;
            new Hall(floor.below(), kind, size).build(level);
            player.teleportTo(level, floor.getX() + 10 + 2 * size, floor.getY() + 3 + size, floor.getZ() + 24 + 3 * size, 150, 5);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            return;
        }
        if (List.of("grapple", "web").contains(name)) {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, of(name.equals("web") ? ModItems.SPIDER_GLOVE : ModItems.GRAPPLE, 1));
            player.teleportTo(level, ground.getX() - 79.5, ground.getY(), ground.getZ() - 10, name.equals("web") ? 12 : 0, name.equals("web") ? -6 : -12);
            return;
        }
        if (name.equals("glider")) {
            net.mew.repalamod.profile.Profiles.change(player.server, net.mew.repalamod.profile.Toggle.GLIDER_SAIL, true);
            player.setItemInHand(InteractionHand.MAIN_HAND, of(ModItems.HANG_GLIDER, 1));
            player.getMainHandItem().getOrCreateTag().putBoolean("Open", true);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.teleportTo(level, ground.getX() - 80.5, ground.getY() + 12, ground.getZ() - 20, 30, 10);
            return;
        }
        if (name.equals("chests")) {
            BlockPos corner = ground.offset(-40, 0, 0);
            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-9, -1, -12), corner.offset(11, 5, 5))) {
                level.setBlockAndUpdate(pos, (pos.getY() < corner.getY() || pos.getZ() > corner.getZ() + 1 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
            }
            for (int i = 0; i < 5; i++) {
                level.setBlockAndUpdate(corner.offset(2 * i - 4, 0, -3), CHESTS.get(i).get().defaultBlockState());
                level.blockEvent(corner.offset(2 * i - 4, 0, -3), CHESTS.get(i).get(), 1, i % 2);
                player.getInventory().setItem(i, new ItemStack(CHESTS.get(i).get()));
            }
            for (int i = 0; i < LUCKY.size(); i++) level.setBlockAndUpdate(corner.offset(i % 5 * 2 - 4, i / 5 * 2, i / 5), LUCKY.get(i).get().defaultBlockState());
            player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 2.2, corner.getZ() - 7.5, 0, 22);
            return;
        }
        if (name.equals("endium_chest")) {
            BlockPos pos = ground.offset(-36, 0, -3);
            var chest = (net.mew.repalamod.content.chest.MetalChestBlockEntity) level.getBlockEntity(pos);
            for (int i = 0; i < 40; i++) chest.setItem(i, new ItemStack(i % 3 == 0 ? ModItems.PALADIUM_INGOT.get() : i % 3 == 1 ? ModItems.TITANE_INGOT.get() : ModItems.ENDIUM_NUGGET.get(), 1 + i));
            level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            return;
        }
        if (name.equals("bosses")) {
            int x = -5;
            for (var type : ModEntities.BOSSES.values()) {
                var boss = type.get().create(level);
                boss.setNoAi(true);
                boss.moveTo(ground.getX() + 0.5 + x, ground.getY(), ground.getZ() - 1, 180, 0);
                boss.setYHeadRot(180);
                boss.yBodyRot = 180;
                level.addFreshEntity(boss);
                x += 4;
            }
            for (int i = -9; i < 15; i++) for (int y = 0; y < 6; y++) level.setBlockAndUpdate(ground.offset(i, y, 0), Blocks.SMOOTH_STONE.defaultBlockState());
            player.teleportTo(level, ground.getX() + 3.5, ground.getY() + 1.2, ground.getZ() - 11.5, 0, 6);
            return;
        }
        if (name.equals("pets")) {
            level.getEntitiesOfClass(GuardianBossEntity.class, new AABB(ground).inflate(40)).forEach(Entity::discard);
            for (PetSpecies species : PetSpecies.values()) {
                PetEntity pet = (species == PetSpecies.CRAB ? ModEntities.CRAB : ModEntities.SNAIL).get().create(level);
                pet.setSpecies(species);
                pet.setNoAi(true);
                pet.moveTo(ground.getX() + 4.0 - species.ordinal() * 1.3, ground.getY(), ground.getZ() - 6.5, 215, 0);
                pet.setYHeadRot(215);
                pet.yBodyRot = 215;
                level.addFreshEntity(pet);
            }
            player.teleportTo(level, ground.getX() + 1.4, ground.getY() + 0.3, ground.getZ() - 10.0, 0, 22);
            return;
        }
        if (name.equals("grinder")) {
            for (int i = -9; i < 15; i++) for (int y = 0; y < 6; y++) level.setBlockAndUpdate(ground.offset(i, y, 0), Blocks.AIR.defaultBlockState());
            level.getEntitiesOfClass(PetEntity.class, new AABB(ground).inflate(40)).forEach(Entity::discard);
            build(level, player);
        }
        if (name.equals("backpack")) {
            ItemStack bag = new ItemStack(ModItems.PALADIUM_BACKPACK.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, bag);
            bag.use(level, player, InteractionHand.MAIN_HAND);
            return;
        }
        if (name.startsWith("sanctuary")) {
            BossKind kind = BossKind.values()[name.charAt(9) - '0'];
            BlockPos floor = new BlockPos(ground.getX() + 60, 215, ground.getZ() + 60 + 48 * kind.ordinal());
            new Hall(floor, kind, 2).build(level);
            var boss = ModEntities.BOSSES.get(kind).get().create(level);
            boss.setNoAi(true);
            boss.moveTo(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() - 5.5, 0, 0);
            boss.setYHeadRot(0);
            boss.yBodyRot = 0;
            level.addFreshEntity(boss);
            player.teleportTo(level, floor.getX() + 4.5, floor.getY() + 2, floor.getZ() + 9.5, 155, 8);
            return;
        }
        if (name.equals("job_gain")) {
            Jobs.give(player, Job.FARMER, 5200);
            Jobs.give(player, Job.HUNTER, 700);
            Jobs.give(player, Job.MINER, 14000);
            Jobs.give(player, Job.MINER, 25);
            return;
        }
        if (name.startsWith("jobs")) {
            if (Jobs.experience(player, Job.MINER) > 0) return;
            Jobs.addLevels(player, Job.MINER, 31);
            Jobs.addLevels(player, Job.FARMER, 12);
            Jobs.addLevels(player, Job.HUNTER, 7);
            Jobs.give(player, Job.MINER, 9000);
            Jobs.give(player, Job.FARMER, 1400);
            Jobs.give(player, Job.HUNTER, 1100);
            return;
        }
        if (name.equals("runes")) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ENDIUM_SWORD.get()));
            return;
        }
        if (name.equals("flasks")) {
            for (int i = 0; i < 9; i++) {
                ItemStack flask = new ItemStack(ModItems.FLASK_BOTTLE.get());
                var fluids = List.of(net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.LAVA, net.mew.repalamod.registry.ModFluids.ANGELIC_WATER.get());
                if (i > 0 && i < 6) FlaskItem.fill(flask, new net.minecraftforge.fluids.FluidStack(net.mew.repalamod.content.alchemy.Sap.values()[i - 1].fluid(), 200 * i), false);
                if (i >= 6) FlaskItem.fill(flask, new net.minecraftforge.fluids.FluidStack(fluids.get(i - 6), 900), false);
                player.getInventory().setItem(i, flask);
            }
            return;
        }
        if (name.equals("advancements")) {
            for (var advancement : player.server.getAdvancements().getAllAdvancements()) {
                if (!advancement.getId().getNamespace().equals(RepalamodMod.MODID)) continue;
                for (String criterion : advancement.getCriteria().keySet()) player.getAdvancements().award(advancement, criterion);
            }
            return;
        }
        BlockPos pos = ground.offset(at(name), name.equals("grinder") ? 1 : 0, 0);
        fill(level, pos, name);
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    /** A click in the window of the menus, from its corner. */
    private static void press(Minecraft minecraft, int x, int y) {
        minecraft.screen.mouseClicked((minecraft.screen.width - 330) / 2.0D + x, (minecraft.screen.height - 214) / 2.0D + y, 0);
    }

    private static int at(String name) {
        return switch (name) {
            case "palafurnace" -> -2;
            case "cobblebreaker" -> -1;
            case "palamachine" -> 0;
            case "crusher" -> 1;
            default -> 4;
        };
    }

    /** A stage above the ground with the new blocks in two rows, the player in front of it. */
    private static void build(ServerLevel level, ServerPlayer player) {
        if (ground == null) ground = new BlockPos(player.getBlockX(), 150, player.getBlockZ());
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-9, -1, -12), ground.offset(11, -1, 5))) level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        set(level, at("palafurnace"), 0, ModBlocks.PALADIUM_FURNACE.get());
        set(level, at("cobblebreaker"), 0, ModBlocks.COBBLEBREAKER.get());
        set(level, at("palamachine"), 0, ModBlocks.PALAMACHINE.get());
        set(level, at("crusher"), 0, ModBlocks.CRUSHER.get());
        BlockPos center = ground.offset(4, 1, 1);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            level.setBlockAndUpdate(pos, (pos.distManhattan(center) == 1 ? ModBlocks.GRINDER_CASING_BLOCK : ModBlocks.GRINDER_FRAME_BLOCK).get().defaultBlockState());
        }
        level.setBlockAndUpdate(center, Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(center.north(), ModBlocks.GRINDER_BLOCK.get().defaultBlockState());
        List<RegistryObject<Block>> spikes = List.of(ModBlocks.WOODEN_SPIKE, ModBlocks.IRON_SPIKE, ModBlocks.GOLDEN_SPIKE, ModBlocks.DIAMOND_SPIKE, ModBlocks.AMETHYST_SPIKE, ModBlocks.TITANE_SPIKE, ModBlocks.PALADIUM_SPIKE, ModBlocks.SLIMEPAD);
        for (int i = 0; i < spikes.size(); i++) set(level, i - 4, -2, spikes.get(i).get());
        List<RegistryObject<Block>> crops = List.of(ModBlocks.EGGPLANT_CROP, ModBlocks.CHERVIL_CROP, ModBlocks.KIWANO_CROP, ModBlocks.ORANGEBLUE_CROP);
        for (int i = 0; i < crops.size(); i++) {
            level.setBlockAndUpdate(ground.offset(i * 2 - 4, -1, -3), Blocks.FARMLAND.defaultBlockState());
            level.setBlock(ground.offset(i * 2 - 4, 0, -3), ((CropBlock) crops.get(i).get()).getStateForAge(7), 2);
        }
        level.setDayTime(6000);
        player.getInventory().clearContent();
        player.teleportTo(level, ground.getX() + 1, ground.getY() + 1.5, ground.getZ() - 5.5, 0, 28);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static void set(ServerLevel level, int x, int z, Block block) {
        level.setBlockAndUpdate(ground.offset(x, 0, z), block.defaultBlockState());
    }

    private static void fill(ServerLevel level, BlockPos pos, String name) {
        switch (name) {
            case "grinder" -> {
                ItemStackHandler items = ((GrinderBlockEntity) level.getBlockEntity(pos)).items;
                items.setStackInSlot(GrinderBlockEntity.INPUT, of(ModItems.PALADIUM_INGOT, 40));
                items.setStackInSlot(GrinderBlockEntity.PATTERN, of(ModItems.SWORD_PATTERN, 1));
                items.setStackInSlot(GrinderBlockEntity.SOCKET, of(ModItems.SOCKET, 1));
                items.setStackInSlot(GrinderBlockEntity.TOOL, of(ModItems.PALADIUM_HAMMER, 1));
                items.setStackInSlot(GrinderBlockEntity.MODIFIER, of(ModItems.FORTUNE_MODIFIER, 1));
            }
            case "palafurnace" -> {
                PalafurnaceBlockEntity furnace = (PalafurnaceBlockEntity) level.getBlockEntity(pos);
                furnace.setItem(PalafurnaceBlockEntity.SLOT_INPUT, new ItemStack(Items.RAW_GOLD, 32));
                furnace.setItem(PalafurnaceBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL, 5));
                furnace.setItem(PalafurnaceBlockEntity.SLOT_OUTPUT, new ItemStack(Items.GOLD_INGOT, 5));
            }
            case "cobblebreaker" -> {
                ItemStackHandler items = ((CobblebreakerBlockEntity) level.getBlockEntity(pos)).items;
                items.setStackInSlot(CobblebreakerBlockEntity.INPUT, new ItemStack(Items.COBBLESTONE, 64));
                items.setStackInSlot(CobblebreakerBlockEntity.UPGRADE, of(ModItems.TITANE_COBBLEBREAKER_UPGRADE, 1));
                for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) {
                    items.setStackInSlot(CobblebreakerBlockEntity.FIRST_OUTPUT + i, new ItemStack(CobblebreakerBlockEntity.PARTICLES.get(i).get(), 20 - 3 * i));
                }
            }
            case "palamachine" -> {
                ItemStackHandler items = ((PalamachineBlockEntity) level.getBlockEntity(pos)).items;
                items.setStackInSlot(0, new ItemStack(PALADIUM_BLOCK.get()));
                for (int i = 1; i < 5; i++) items.setStackInSlot(i, of(ModItems.PALADIUM_INGOT, 1));
            }
            case "crusher" -> {
                ItemStackHandler items = ((CrusherBlockEntity) level.getBlockEntity(pos)).items;
                items.setStackInSlot(CrusherBlockEntity.INPUT, of(ModItems.EGGPLANT, 64));
                items.setStackInSlot(CrusherBlockEntity.FUEL, of(ModItems.GOLD_MIXED_COAL, 6));
            }
            default -> throw new IllegalArgumentException(name);
        }
    }

    private static ItemStack of(RegistryObject<Item> item, int count) {
        return new ItemStack(item.get(), count);
    }

    /** Three objects with their description, side by side. */
    /** Switches the corruption on by real clicks in the pause menu, where the game stands still. */
    private static final class Tooltips extends net.minecraft.client.gui.screens.Screen {
        private final ItemStack sword = of(ModItems.ANTIQUE_CHESTPLATE, 1), ring = of(ModItems.KEYRING, 1);

        private final boolean legend;
        private final ItemStack pickaxe = of(ModItems.GOD_PICKAXE, 1), gauntlet = of(ModItems.INFINITE_GAUNTLET, 1);

        private Tooltips(boolean legend) {
            super(net.minecraft.network.chat.Component.empty());
            this.legend = legend;
            net.mew.repalamod.content.legendary.GodPickaxeItem.setMined(pickaxe, 9000);
            for (var upgrade : net.mew.repalamod.content.legendary.GodPickaxeItem.Upgrade.values()) net.mew.repalamod.content.legendary.GodPickaxeItem.add(pickaxe, upgrade);
            var random = net.minecraft.util.RandomSource.create(7);
            net.mew.repalamod.content.rune.Rune.draw(4, random).write(sword);
            net.mew.repalamod.content.treasure.KeyringItem.add(ring, of(ModItems.PALADIUM_KEY, 3));
            net.mew.repalamod.content.treasure.KeyringItem.add(ring, of(ModItems.TALIKUS_KEY, 1));
        }

        @Override
        public void render(net.minecraft.client.gui.GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (legend) {
                for (int i = 0; i < 20; i++) {
                    ItemStack step = of(ModItems.GOD_PICKAXE, 1);
                    net.mew.repalamod.content.legendary.GodPickaxeItem.setMined(step, net.mew.repalamod.content.legendary.GodPickaxeItem.needed(i + 1));
                    g.renderItem(step, 10 + 20 * i, 8);
                }
                List<RegistryObject<Item>> all = List.of(ModItems.GOD_SMELT_UPGRADE, ModItems.GOD_WIDE_UPGRADE, ModItems.OBSIDIAN_PICKAXE, ModItems.LUCKY_SWORD, ModItems.ENDIUM_GAUNTLET, ModItems.INFINITE_GAUNTLET, ModItems.GRAPPLE, ModItems.SPIDER_GLOVE, ModItems.WITHER_SKULL_FRAGMENT, ModItems.SPACE_BURGER, ModItems.LUCKY_BEANS);
                for (int i = 0; i < all.size(); i++) g.renderItem(of(all.get(i), 1), 10 + 24 * i, 30);
                for (int i = 0; i < 4; i++) {
                    ItemStack step = of(ModItems.LUCKY_SWORD, 1);
                    net.mew.repalamod.content.legendary.LuckySwordItem.setLuck(step, i);
                    g.renderItem(step, 310 + 20 * i, 30);
                }
                g.renderTooltip(font, pickaxe, 0, 70);
                return;
            }
            List<RegistryObject<Item>> row = List.of(ModItems.COMMON_RUNE_FRAGMENT, ModItems.RARE_RUNE_FRAGMENT, ModItems.COMMON_RUNE, ModItems.RARE_RUNE, ModItems.EPIC_RUNE, ModItems.LEGENDARY_RUNE, ModItems.KEYRING);
            for (int i = 0; i < row.size(); i++) g.renderItem(of(row.get(i), 1), 20 + 24 * i, 12);
            g.renderTooltip(font, sword, 8, 60);
            g.renderTooltip(font, ring, 210, 120);
        }
    }
}
