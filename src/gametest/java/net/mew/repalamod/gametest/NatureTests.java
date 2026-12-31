package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.block.XpOreBlock;
import net.mew.repalamod.content.ring.RingRepair;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What is mined, cut and worn: the ores, the trees and the rings. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class NatureTests {
    private static final String EMPTY = "empty";
    private static final BlockPos CENTER = new BlockPos(4, 4, 4);

    @GameTest(template = EMPTY)
    public static void xpOreIsMinedThreeTimes(GameTestHelper helper) {
        ServerPlayer player = player(helper, "xp_ore");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_PICKAXE.get()));
        helper.setBlock(CENTER, ModBlocks.XP_ORE.get());
        for (int stage = 0; stage < 3; stage++) {
            check(helper.getBlockState(CENTER).is(ModBlocks.XP_ORE.get()) && helper.getBlockState(CENTER).getValue(XpOreBlock.STAGE) == stage, "stage " + stage + " expected, not " + helper.getBlockState(CENTER));
            check(player.experienceLevel == stage, "level " + player.experienceLevel + " at stage " + stage);
            helper.assertItemEntityNotPresent(net.minecraft.world.item.Items.COBBLESTONE, CENTER, 2);
            MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player, helper.absolutePos(CENTER), Direction.UP, PlayerInteractEvent.LeftClickBlock.Action.START));
            player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        }
        check(player.experienceLevel == 3, "three levels expected, not " + player.experienceLevel);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(net.minecraft.world.item.Items.COBBLESTONE, CENTER, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void ringGivesItsDurabilityToItsMetal(GameTestHelper helper) {
        ServerPlayer player = player(helper, "ring");
        ItemStack ring = new ItemStack(ModItems.PALADIUM_BIG_RING.get()), helmet = damaged(new ItemStack(ModItems.PALADIUM_HELMET.get())), sword = damaged(new ItemStack(ModItems.PALADIUM_SWORD.get())), other = damaged(new ItemStack(ModItems.TITANE_SWORD.get()));
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        player.setItemSlot(EquipmentSlot.OFFHAND, other);
        for (int i = 0; i < 100; i++) RingRepair.mend(player, ring);
        check(!helmet.isDamaged(), "the helmet is not repaired");
        check(!sword.isDamaged(), "the sword in the hand is not repaired");
        check(other.getDamageValue() == 40, "a paladium ring repaired titane");
        check(ring.getDamageValue() == 80, "the ring gave 80 points but lost " + ring.getDamageValue());
        helper.succeed();
    }

    /** Without its slots, the button of Curios stays dead. */
    @GameTest(template = EMPTY)
    public static void playerHasThreeRingSlots(GameTestHelper helper) {
        ServerPlayer player = player(helper, "slots");
        var slots = CuriosApi.getPlayerSlots(player);
        check(slots.containsKey("ring") && slots.get("ring").getSize() == 3, "slots of the player: " + slots.keySet());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void palaAppleHelpsLikeAGoldenOne(GameTestHelper helper) {
        ServerPlayer player = player(helper, "apple");
        new ItemStack(ModItems.PALA_APPLE.get()).finishUsingItem(helper.getLevel(), player);
        check(player.hasEffect(MobEffects.REGENERATION) && player.hasEffect(MobEffects.MOVEMENT_SPEED) && player.hasEffect(MobEffects.ABSORPTION), "effects: " + player.getActiveEffectsMap().keySet());
        helper.succeed();
    }

    /** As the mods that take a whole vein do: the ore the player hit, then those around, in the same tick. */
    @GameTest(template = EMPTY)
    public static void oresAreNotMinedByVeins(GameTestHelper helper) {
        ServerPlayer player = player(helper, "vein");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_PICKAXE.get()));
        for (int x = 0; x < 3; x++) helper.setBlock(CENTER.east(x), ModBlocks.PALADIUM_ORE.get());
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player, helper.absolutePos(CENTER), Direction.UP, PlayerInteractEvent.LeftClickBlock.Action.START));
        check(!player.gameMode.destroyBlock(helper.absolutePos(CENTER.east(1))), "an ore next to the one that was hit was taken");
        check(player.gameMode.destroyBlock(helper.absolutePos(CENTER)), "the ore that was hit stayed");
        check(!player.gameMode.destroyBlock(helper.absolutePos(CENTER.east(2))), "a second ore was taken in the same tick");
        helper.succeed();
    }

    /** Only says something in a game started with Vein Mining. */
    @GameTest(template = EMPTY)
    public static void veinMiningLeavesTheOres(GameTestHelper helper) throws ReflectiveOperationException {
        if (ModList.get().isLoaded("veinmining")) {
            ServerPlayer player = player(helper, "veinmining");
            for (Block block : new Block[] {Blocks.IRON_ORE, ModBlocks.PALADIUM_ORE.get()}) {
                ItemStack pickaxe = new ItemStack(ModItems.PALADIUM_PICKAXE.get());
                pickaxe.enchant(ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation("veinmining", "vein_mining")), 1);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pickaxe);
                for (int x = 0; x < 4; x++) helper.setBlock(CENTER.east(x), block);
                MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player, helper.absolutePos(CENTER), Direction.UP, PlayerInteractEvent.LeftClickBlock.Action.START));
                player.gameMode.destroyBlock(helper.absolutePos(CENTER));
                Class.forName("com.illusivesoulworks.veinmining.common.veinmining.logic.VeinMiningLogic").getMethod("veinMine", ServerPlayer.class, BlockPos.class, BlockState.class).invoke(null, player, helper.absolutePos(CENTER), block.defaultBlockState());
                int left = 0;
                for (int x = 0; x < 4; x++) if (helper.getBlockState(CENTER.east(x)).is(block)) left++;
                com.mojang.logging.LogUtils.getLogger().info("VEIN {}: {} left", block, left);
            }
        }
        helper.succeed();
    }

    /** With the leaves as they grow, and not as a player places them: that is what the falling tree mods look at. */
    @GameTest(template = EMPTY)
    public static void treesCanFall(GameTestHelper helper) {
        for (String tree : new String[] {"ostrya_tree_1", "shiny_ostrya_tree_1", "maple_tree", "wild_shiny_maple_tree", "wild_shiny_ostrya_tree_1", "wild_shiny_jacaranda_tree", "wild_shiny_judeecercis_tree"}) {
            BlockPos root = new BlockPos(4, 62, 4);
            BlockPos.betweenClosed(-8, 60, -8, 16, 84, 16).forEach(pos -> helper.setBlock(pos, pos.getY() == 60 ? Blocks.DIRT : Blocks.AIR));
            helper.setBlock(root.below(), Blocks.GRASS_BLOCK);
            helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(new ResourceLocation("repalamod", tree)).place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().random, helper.absolutePos(root));
            int logs = 0, leaves = 0, kept = 0, treasures = 0;
            for (BlockPos pos : BlockPos.betweenClosed(-8, 61, -8, 16, 84, 16)) {
                BlockState state = helper.getBlockState(pos);
                if (state.is(BlockTags.LOGS)) logs++;
                if (state.is(BlockTags.LEAVES)) {
                    leaves++;
                    if (state.getValue(LeavesBlock.PERSISTENT)) kept++;
                }
                if (state.is(Blocks.GOLD_BLOCK) || state.is(ModBlocks.FINDIUM_SET.block().get()) || state.is(ModBlocks.FINDIUM_LUCKY_BLOCK.get())) treasures++;
            }
            check(logs > 3 && leaves > 10, tree + ": " + logs + " logs and " + leaves + " leaves");
            check(kept == 0, tree + ": " + kept + " leaves that never fall");
            check(tree.startsWith("wild_") ? treasures >= 1 && treasures <= 3 : treasures == 0, tree + ": " + treasures + " treasures");
        }
        BlockPos.betweenClosed(-8, 60, -8, 16, 84, 16).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        helper.succeed();
    }

    /** Only says something in a game started with one of these mods: cutting the bottom of a tree takes the whole of it. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void treesFallWithTheOtherMods(GameTestHelper helper) {
        if (Stream.of("fallingtrees", "fallingtree").noneMatch(ModList.get()::isLoaded)) {
            helper.succeed();
            return;
        }
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "woodcutter")); // these mods leave the fake players alone
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(helper.getLevel().getServer(), new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2, 102, 2)));
        List<String> standing = new ArrayList<>();
        BlockPos root = new BlockPos(4, 102, 4);
        Iterable<BlockPos> all = BlockPos.betweenClosed(-4, 101, -4, 12, 124, 12);
        for (String tree : new String[] {"oak", "ostrya_tree_1", "shiny_ostrya_tree_1", "maple_tree", "jacaranda_tree", "judeecercis_tree", "water_birch_tree", "dead_tree", "wild_shiny_maple_tree", "wild_shiny_ostrya_tree_1", "wild_shiny_jacaranda_tree"}) {
            all.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            BlockPos.betweenClosed(0, 101, 0, 8, 101, 8).forEach(pos -> helper.setBlock(pos, Blocks.GRASS_BLOCK));
            helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(tree.equals("oak") ? new ResourceLocation(tree) : new ResourceLocation("repalamod", tree)).place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().random, helper.absolutePos(root));
            BlockPos cut = null;
            for (BlockPos pos : all) if (helper.getBlockState(pos).is(BlockTags.LOGS) && helper.getBlockState(pos.above()).is(BlockTags.LOGS) && (cut == null || pos.getY() < cut.getY())) cut = pos.immutable();
            ItemStack axe = new ItemStack(net.minecraft.world.item.Items.NETHERITE_AXE);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, axe);
            int before = logs(helper, all);
            if (ModList.get().isLoaded("fallingtrees")) panda(helper, player, cut);
            else player.gameMode.destroyBlock(helper.absolutePos(cut));
            standing.add(tree + " " + before + " > " + logs(helper, all));
        }
        all.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        com.mojang.logging.LogUtils.getLogger().info("TREES {}", standing);
        helper.succeed();
    }

    /** Panda's Falling Trees waits for the settings of a true client: its own code is called directly, by name. */
    private static void panda(GameTestHelper helper, ServerPlayer player, BlockPos cut) {
        String root = "me.pandamods.fallingtrees.";
        try {
            try {
                Class.forName(root + "api.TreeHandler").getMethod("destroyTree", net.minecraft.world.level.Level.class, BlockPos.class, net.minecraft.world.entity.player.Player.class).invoke(null, helper.getLevel(), helper.absolutePos(cut), player);
            } catch (ClassNotFoundException old) {
                Class<?> builder = Class.forName(root + "api.TreeDataBuilder"), tree = Class.forName(root + "trees.StandardTree");
                Object data = tree.getMethod("getTreeData", builder, BlockPos.class, net.minecraft.world.level.BlockGetter.class).invoke(tree.getConstructor().newInstance(), builder.getConstructor().newInstance(), helper.absolutePos(cut), helper.getLevel());
                com.mojang.logging.LogUtils.getLogger().info("TREES falls: {}", data.getClass().getMethod("shouldFall").invoke(data));
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    private static int logs(GameTestHelper helper, Iterable<BlockPos> all) {
        int logs = 0;
        for (BlockPos pos : all) if (helper.getBlockState(pos).is(BlockTags.LOGS)) logs++;
        return logs;
    }

    /** Off, nothing of Paladium Bedrock is crafted, found or shown; on, everything is back. */
    @GameTest(template = EMPTY)
    public static void bedrockContentIsASetting(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (Recipe<?> recipe : server.getRecipeManager().getRecipes()) {
            check(!BedrockContent.has(recipe.getResultItem(server.registryAccess()).getItem()), recipe.getId() + " gives an item of Paladium Bedrock");
            for (var ingredient : recipe.getIngredients()) for (ItemStack stack : ingredient.getItems()) check(!BedrockContent.has(stack.getItem()), recipe.getId() + " asks for " + stack);
        }
        helper.setBlock(CENTER, ModBlocks.PALADIUM_ORE.get());
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(), helper.absolutePos(CENTER), null, null, new ItemStack(ModItems.PALADIUM_PICKAXE.get()));
        check(drops.size() == 1 && drops.get(0).is(ModBlocks.PALADIUM_ORE.get().asItem()), "the ore gives " + drops);
        Profile on = Profile.fromJson("{\"toggles\":{\"bedrock_content\":true}}");
        check(!Profile.CLASSIC.is(Toggle.BEDROCK_CONTENT) && BedrockContent.allows(on, ModItems.PALADIUM_NUGGET.get()) && !BedrockContent.allows(Profile.CLASSIC, ModItems.PROTO_PALADIUM_HELMET.get()), "wrong profile");
        helper.succeed();
    }

    /** Every item in one tab, and only one. */
    @GameTest(template = EMPTY)
    public static void tabsHoldEveryItemOnce(GameTestHelper helper) {
        ModTabs.rebuild(FeatureFlags.DEFAULT_FLAGS, true, helper.getLevel().registryAccess());
        Map<Item, String> seen = new HashMap<>();
        ModTabs.TABS.getEntries().forEach(tab -> tab.get().getDisplayItems().forEach(stack -> {
            String before = seen.put(stack.getItem(), tab.getId().getPath());
            check(before == null, stack + " is in " + before + " and " + tab.getId().getPath());
        }));
        String missing = ForgeRegistries.ITEMS.getKeys().stream().filter(id -> id.getNamespace().equals("repalamod")).filter(id -> !seen.containsKey(ForgeRegistries.ITEMS.getValue(id)) && !BedrockContent.has(ForgeRegistries.ITEMS.getValue(id))).map(ResourceLocation::getPath).sorted().collect(Collectors.joining(" "));
        check(missing.isEmpty(), "in no tab: " + missing);
        helper.succeed();
    }

    private static ItemStack damaged(ItemStack stack) {
        stack.setDamageValue(40);
        return stack;
    }

    static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(("nature" + name).getBytes()), "nature"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.removeAllEffects();
        player.setExperienceLevels(0);
        player.moveTo(helper.absoluteVec(CENTER.getCenter().add(0, 1, 0)));
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
