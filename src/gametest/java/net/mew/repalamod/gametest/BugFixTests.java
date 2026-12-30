package net.mew.repalamod.gametest;

import net.mew.repalamod.grinder.GrinderBlockEntity;
import net.mew.repalamod.grinder.GrinderRecipes;
import net.mew.repalamod.grinder.GrinderStructure;
import net.mew.repalamod.init.RepalamodModBlocks;
import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.modifier.Modifier;
import net.mew.repalamod.modifier.Modifiers;
import net.mew.repalamod.palafurnace.PalafurnaceBlockEntity;
import net.mew.repalamod.procedures.ArmorEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** One test per bug fixed in phase 2 of the overhaul. Run them in game with "/test runall". */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class BugFixTests {
    private static final String EMPTY = "empty";
    private static final BlockPos CENTER = new BlockPos(4, 4, 4);

    // --- Tags -------------------------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void vanillaAxeAndButtonTagsLoad(GameTestHelper helper) {
        check(Blocks.OAK_LOG.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "oak logs are not mineable with an axe");
        check(Blocks.OAK_BUTTON.defaultBlockState().is(BlockTags.WOODEN_BUTTONS), "the vanilla wooden_buttons tag is empty");
        check(state(RepalamodModBlocks.JACARANDA_BUTTON).is(BlockTags.WOODEN_BUTTONS), "jacaranda button is not a wooden button");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void moddedPlanksWorkInVanillaRecipes(GameTestHelper helper) {
        TransientCraftingContainer grid = new TransientCraftingContainer(player(helper).inventoryMenu, 2, 2);
        for (int slot = 0; slot < 4; slot++) grid.setItem(slot, stack(RepalamodModItems.MAPLE_PLANKS));
        ItemStack result = helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        check(result.is(Items.CRAFTING_TABLE), "4 maple planks give " + result);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void hardBlocksNeedTheRightTool(GameTestHelper helper) {
        for (RegistryObject<Block> block : List.of(RepalamodModBlocks.TITANE_BLOCK, RepalamodModBlocks.DEEPSLATE_PALADIUM_ORE,
                RepalamodModBlocks.TRIXIUM_ORE, RepalamodModBlocks.GRINDER_CASING_BLOCK)) {
            check(!new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state(block)), block.getId() + " drops with a wooden pickaxe");
            check(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(state(block)), block.getId() + " never drops");
        }
        helper.succeed();
    }

    // --- Tools and modifiers ----------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void hammerMinesThreeByThree(GameTestHelper helper) {
        mine(helper, stack(RepalamodModItems.PALADIUM_HAMMER));
        check(countStone(helper) == 125 - 9, "blocks mined: " + (125 - countStone(helper)));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void greenHammerMinesThreeDeep(GameTestHelper helper) {
        mine(helper, stack(RepalamodModItems.GREEN_PALADIUM_HAMMER));
        check(countStone(helper) == 125 - 27, "blocks mined: " + (125 - countStone(helper)));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void hammerRespectsClaims(GameTestHelper helper) {
        BlockPos claimed = helper.absolutePos(CENTER);
        Consumer<BlockEvent.BreakEvent> claim = event -> {
            if (event.getPos().equals(claimed)) event.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, BlockEvent.BreakEvent.class, claim);
        try {
            mine(helper, stack(RepalamodModItems.PALADIUM_HAMMER));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(claim);
        }
        check(countStone(helper) == 125, "blocks mined in a claim: " + (125 - countStone(helper)));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void everyModifierMatchesAnItem(GameTestHelper helper) {
        for (Modifier modifier : Modifier.values()) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", modifier.itemPath));
            check(item != null && Modifier.of(new ItemStack(item)) == modifier, "no item for the modifier " + modifier);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void modifiersActAsEnchantments(GameTestHelper helper) {
        for (RegistryObject<Item> tool : List.of(RepalamodModItems.PALADIUM_HAMMER, RepalamodModItems.TITANE_EXCAVATOR)) {
            ItemStack stack = stack(tool);
            Modifiers.add(stack, Modifier.FORTUNE);
            Modifiers.add(stack, Modifier.SPEED);
            Modifiers.add(stack, Modifier.AUTOREPAIR);
            check(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack) == 1, tool.getId() + ": no Fortune");
            check(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY, stack) == 2, tool.getId() + ": no Speed");
            check(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING, stack) == 1, tool.getId() + ": no Auto Repair");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void smeltModifierSmeltsDrops(GameTestHelper helper) {
        ItemStack hammer = stack(RepalamodModItems.PALADIUM_HAMMER);
        List<ItemStack> raw = Block.getDrops(Blocks.IRON_ORE.defaultBlockState(), helper.getLevel(), helper.absolutePos(CENTER), null, null, hammer);
        check(raw.size() == 1 && raw.get(0).is(Items.RAW_IRON), "without the modifier: " + raw);
        Modifiers.add(hammer, Modifier.SMELT);
        List<ItemStack> smelted = Block.getDrops(Blocks.IRON_ORE.defaultBlockState(), helper.getLevel(), helper.absolutePos(CENTER), null, null, hammer);
        check(smelted.size() == 1 && smelted.get(0).is(Items.IRON_INGOT), "with the modifier: " + smelted);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void endiumAxeIsAnAxe(GameTestHelper helper) {
        ItemStack axe = stack(RepalamodModItems.ENDIUM_AXE);
        check(axe.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) > 10, "slow on wood");
        check(axe.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 1, "still mines stone like a pickaxe");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void paladiumBowUsesBowEnchantments(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER)));
        player.getInventory().add(new ItemStack(Items.ARROW, 2));
        ItemStack bow = stack(RepalamodModItems.PALADIUM_BOW);
        bow.enchant(Enchantments.POWER_ARROWS, 5);
        bow.enchant(Enchantments.INFINITY_ARROWS, 1);
        bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration() - 20);
        List<Arrow> arrows = helper.getEntities(EntityType.ARROW, CENTER, 5);
        check(arrows.size() == 1, "arrows shot: " + arrows.size());
        check(arrows.get(0).isCritArrow(), "a full draw is not critical");
        check(arrows.get(0).getBaseDamage() > 5, "Power is ignored: " + arrows.get(0).getBaseDamage());
        check(player.getInventory().countItem(Items.ARROW) == 2, "Infinity is ignored");
        arrows.forEach(Arrow::discard);
        helper.succeed();
    }

    // --- Machines ---------------------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void everyGrinderRecipeGivesAnItem(GameTestHelper helper) {
        for (Map.Entry<String, GrinderRecipes.Recipe> entry : GrinderRecipes.all().entrySet()) {
            check(ForgeRegistries.ITEMS.containsKey(new ResourceLocation("repalamod", entry.getKey())), "unknown pattern " + entry.getKey());
            for (boolean green : new boolean[] {false, true}) {
                ItemStack result = GrinderRecipes.result(entry.getValue(), green);
                // Excavator heads do not exist yet: they come with the crafting work of phase 5.
                if (result.isEmpty() && entry.getKey().equals("excavator_pattern")) continue;
                check(!result.isEmpty(), "no result for " + entry.getKey() + (green ? " (green)" : ""));
                if (!GrinderRecipes.isHead(result)) continue;
                check(!GrinderRecipes.assemble(result, stack(RepalamodModItems.IRON_STICK)).isEmpty(), result + " cannot be assembled");
            }
        }
        check(GrinderBlockEntity.isSocket(stack(RepalamodModItems.SOCKET)), "the socket item is not accepted");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void grinderStructureIsRecognised(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))) {
            int distance = pos.distManhattan(CENTER);
            helper.setBlock(pos, (distance == 1 ? RepalamodModBlocks.GRINDER_CASING_BLOCK : RepalamodModBlocks.GRINDER_FRAME_BLOCK).get());
        }
        BlockPos controller = CENTER.relative(Direction.NORTH);
        helper.setBlock(controller, RepalamodModBlocks.GRINDER_BLOCK.get());
        helper.setBlock(CENTER, Blocks.LAVA);
        check(GrinderStructure.isValid(helper.getLevel(), helper.absolutePos(controller)), "complete structure refused");
        helper.setBlock(CENTER.above(), Blocks.STONE);
        check(!GrinderStructure.isValid(helper.getLevel(), helper.absolutePos(controller)), "incomplete structure accepted");
        helper.setBlock(CENTER, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void furnaceSmeltsAndKeepsExperience(GameTestHelper helper) {
        helper.setBlock(CENTER, RepalamodModBlocks.PALADIUM_FURNACE.get());
        PalafurnaceBlockEntity furnace = (PalafurnaceBlockEntity) helper.getBlockEntity(CENTER);
        furnace.setItem(PalafurnaceBlockEntity.SLOT_INPUT, new ItemStack(Items.RAW_GOLD, 2));
        furnace.setItem(PalafurnaceBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL));
        furnace.setItem(PalafurnaceBlockEntity.SLOT_UPGRADE, stack(RepalamodModItems.FURNACE_UPGRADE));
        helper.runAfterDelay(215, () -> {
            ItemStack output = furnace.getItem(PalafurnaceBlockEntity.SLOT_OUTPUT);
            check(output.is(Items.GOLD_INGOT) && output.getCount() == 2, "output after 2 boosted smelts: " + output);
            BlockPos pos = helper.absolutePos(CENTER);
            check(helper.getBlockState(CENTER).getAnalogOutputSignal(helper.getLevel(), pos) > 0, "no comparator signal");
            helper.getLevel().destroyBlock(pos, false);
            helper.assertEntityPresent(EntityType.EXPERIENCE_ORB, CENTER, 3);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    // --- Armour -----------------------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void removingArmourKeepsPotionEffects(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3000, 0));
        player.setItemSlot(EquipmentSlot.FEET, stack(RepalamodModItems.GREEN_PALADIUM_BOOTS));
        armourTick(player);
        check(player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 1, "the boots do not give Speed II");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        armourTick(player);
        MobEffectInstance speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
        check(speed != null && speed.getAmplifier() == 0 && speed.getDuration() > 2000, "potion lost: " + speed);
        player.removeAllEffects();

        player.setItemSlot(EquipmentSlot.FEET, stack(RepalamodModItems.GREEN_PALADIUM_BOOTS));
        armourTick(player);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        armourTick(player);
        check(!player.hasEffect(MobEffects.MOVEMENT_SPEED), "the boots' effect stays after removing them");
        helper.succeed();
    }

    // --- Data -------------------------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void customAdvancementsLoad(GameTestHelper helper) {
        for (String id : List.of("hj", "sp", "woods", "wowtrixium", "xp_fruit")) {
            check(helper.getLevel().getServer().getAdvancements().getAdvancement(new ResourceLocation("repalamod", id)) != null,
                    "advancement not loaded: " + id);
        }
        helper.succeed();
    }

    // --- Helpers ----------------------------------------------------------------------------------------------------

    /** Fills a 5x5x5 stone cube around the centre and breaks its middle front block, facing south. */
    private static void mine(GameTestHelper helper, ItemStack tool) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, -2, 0), CENTER.offset(2, 2, 4))) helper.setBlock(pos, Blocks.STONE);
        ServerPlayer player = player(helper);
        Vec3 target = Vec3.atCenterOf(helper.absolutePos(CENTER));
        player.setPos(target.x, target.y - player.getEyeHeight(), target.z - 2);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
    }

    private static int countStone(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, -2, 0), CENTER.offset(2, 2, 4))) {
            if (helper.getBlockState(pos).is(Blocks.STONE)) count++;
        }
        return count;
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        return player;
    }

    private static void armourTick(ServerPlayer player) {
        player.tickCount = 0;
        ArmorEffects.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    private static ItemStack stack(RegistryObject<Item> item) {
        return new ItemStack(item.get());
    }

    private static BlockState state(RegistryObject<Block> block) {
        return block.get().defaultBlockState();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
