package net.mew.repalamod.gametest;

import net.mew.repalamod.content.grinder.GrinderBlockEntity;
import net.mew.repalamod.content.grinder.GrinderMetal;
import net.mew.repalamod.content.grinder.GrinderRecipes;
import net.mew.repalamod.content.grinder.GrinderStructure;
import net.mew.repalamod.content.grinder.GrindingRecipe;
import net.mew.repalamod.content.modifier.Modifier;
import net.mew.repalamod.content.modifier.Modifiers;
import net.mew.repalamod.content.furnace.PalafurnaceBlockEntity;
import net.mew.repalamod.content.armor.ArmorEffects;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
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

import java.util.HashMap;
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
        check(state(ModBlocks.JACARANDA.button()).is(BlockTags.WOODEN_BUTTONS), "jacaranda button is not a wooden button");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void moddedPlanksWorkInVanillaRecipes(GameTestHelper helper) {
        TransientCraftingContainer grid = new TransientCraftingContainer(player(helper).inventoryMenu, 2, 2);
        for (int slot = 0; slot < 4; slot++) grid.setItem(slot, new ItemStack(ModBlocks.MAPLE.planks().get()));
        ItemStack result = helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        check(result.is(Items.CRAFTING_TABLE), "4 maple planks give " + result);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void hardBlocksNeedTheRightTool(GameTestHelper helper) {
        for (RegistryObject<Block> block : List.of(ModBlocks.TITANE_SET.block(), ModBlocks.DEEPSLATE_PALADIUM_ORE,
                ModBlocks.TRIXIUM_ORE, ModBlocks.GRINDER_CASING_BLOCK)) {
            check(!new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state(block)), block.getId() + " drops with a wooden pickaxe");
            check(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(state(block)), block.getId() + " never drops");
        }
        helper.succeed();
    }

    // --- Tools and modifiers ----------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void hammerMinesThreeByThree(GameTestHelper helper) {
        mine(helper, stack(ModItems.PALADIUM_HAMMER));
        check(countStone(helper) == 125 - 9, "blocks mined: " + (125 - countStone(helper)));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void greenHammerMinesThreeDeep(GameTestHelper helper) {
        mine(helper, stack(ModItems.GREEN_PALADIUM_HAMMER));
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
            mine(helper, stack(ModItems.PALADIUM_HAMMER));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(claim);
        }
        check(countStone(helper) == 125, "blocks mined in a claim: " + (125 - countStone(helper)));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void everyModifierMatchesAnItem(GameTestHelper helper) {
        for (Modifier modifier : Modifier.values()) {
            check(Modifier.of(new ItemStack(modifier.item())) == modifier, "no item for the modifier " + modifier);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void modifiersActAsEnchantments(GameTestHelper helper) {
        for (RegistryObject<Item> tool : List.of(ModItems.PALADIUM_HAMMER, ModItems.TITANE_EXCAVATOR)) {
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
        ItemStack hammer = stack(ModItems.PALADIUM_HAMMER);
        List<ItemStack> raw = Block.getDrops(Blocks.IRON_ORE.defaultBlockState(), helper.getLevel(), helper.absolutePos(CENTER), null, null, hammer);
        check(raw.size() == 1 && raw.get(0).is(Items.RAW_IRON), "without the modifier: " + raw);
        Modifiers.add(hammer, Modifier.SMELT);
        List<ItemStack> smelted = Block.getDrops(Blocks.IRON_ORE.defaultBlockState(), helper.getLevel(), helper.absolutePos(CENTER), null, null, hammer);
        check(smelted.size() == 1 && smelted.get(0).is(Items.IRON_INGOT), "with the modifier: " + smelted);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void endiumAxeIsAnAxe(GameTestHelper helper) {
        ItemStack axe = stack(ModItems.ENDIUM_AXE);
        check(axe.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) > 10, "slow on wood");
        check(axe.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 1, "still mines stone like a pickaxe");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void paladiumBowUsesBowEnchantments(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER)));
        player.getInventory().add(new ItemStack(Items.ARROW, 2));
        ItemStack bow = stack(ModItems.PALADIUM_BOW);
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
        List<GrindingRecipe> recipes = GrinderRecipes.grinding(helper.getLevel());
        for (GrinderMetal metal : GrinderMetal.values()) {
            check(recipes.stream().anyMatch(recipe -> recipe.metal() == metal), "no recipe for " + metal);
        }
        for (GrindingRecipe recipe : recipes) {
            check(!recipe.result().isEmpty() && !recipe.pattern().isEmpty(), "incomplete recipe " + recipe.id());
            if (!recipe.id().getPath().endsWith("_head")) continue;
            check(!GrinderRecipes.assemble(helper.getLevel(), recipe.result(), stack(ModItems.IRON_STICK)).isEmpty() && GrinderRecipes.assemble(helper.getLevel(), recipe.result(), new ItemStack(Items.STICK)).isEmpty(),
                    recipe.result() + " cannot be assembled");
        }
        helper.succeed();
    }

    /** Tables and Grinder together: what a thing melts into never exceeds the ingots spent on it. */
    @GameTest(template = EMPTY)
    public static void meltingNeverMakesMetal(GameTestHelper helper) {
        var level = helper.getLevel();
        for (GrinderMetal metal : GrinderMetal.values()) {
            Map<Item, Double> cost = new HashMap<>();
            cost.put(metal.ingot(), 1.0D);
            List<net.minecraft.world.item.crafting.CraftingRecipe> crafts = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
            var made = crafts.stream().map(recipe -> recipe.getResultItem(level.registryAccess()).getItem()).collect(java.util.stream.Collectors.toSet());
            for (GrindingRecipe recipe : GrinderRecipes.grinding(level)) if (recipe.metal() == metal && !recipe.result().is(metal.ingot())) cost.merge(recipe.result().getItem(), (double) recipe.cost() / recipe.result().getCount(), Math::min);
            for (boolean again = true; again; ) {
                again = false;
                for (var recipe : crafts) {
                    ItemStack result = recipe.getResultItem(level.registryAccess());
                    if (result.isEmpty() || result.is(metal.ingot())) continue;
                    double sum = 0;
                    for (var ingredient : recipe.getIngredients()) {
                        double cheapest = Double.POSITIVE_INFINITY;
                        for (ItemStack choice : ingredient.getItems()) cheapest = Math.min(cheapest, cost.getOrDefault(choice.getItem(), made.contains(choice.getItem()) ? Double.POSITIVE_INFINITY : 0.0D));
                        if (!ingredient.isEmpty()) sum += cheapest;
                    }
                    if (sum / result.getCount() < cost.getOrDefault(result.getItem(), Double.POSITIVE_INFINITY) - 1.0E-6D) {
                        cost.put(result.getItem(), sum / result.getCount());
                        again = true;
                    }
                }
            }
            int checked = 0;
            for (var entry : cost.entrySet()) {
                int back = metal.meltsInto(new ItemStack(entry.getKey()));
                // a fixed head costs one ingot more than the head alone
                check(back <= entry.getValue() + 1.0E-6D, entry.getKey() + " costs " + entry.getValue() + " but melts into " + back);
                if (back > 0) checked++;
            }
            check(checked >= 6, metal + ": only " + checked);
            for (GrindingRecipe recipe : GrinderRecipes.grinding(level)) {
                if (recipe.metal() != metal || !recipe.id().getPath().endsWith("_head")) continue;
                int back = metal.meltsInto(GrinderRecipes.assemble(level, recipe.result(), stack(ModItems.IRON_STICK)));
                check(back > 0 && back <= recipe.cost() + GrinderBlockEntity.ASSEMBLY_COST, recipe.id() + " gives back " + back);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void grinderStructureIsRecognised(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))) {
            int distance = pos.distManhattan(CENTER);
            helper.setBlock(pos, (distance == 1 ? ModBlocks.GRINDER_CASING_BLOCK : ModBlocks.GRINDER_FRAME_BLOCK).get());
        }
        BlockPos controller = CENTER.relative(Direction.NORTH);
        helper.setBlock(controller, ModBlocks.GRINDER_BLOCK.get());
        helper.setBlock(CENTER, Blocks.LAVA);
        check(GrinderStructure.isValid(helper.getLevel(), helper.absolutePos(controller)), "complete structure refused");
        helper.setBlock(CENTER.above(), Blocks.STONE);
        check(!GrinderStructure.isValid(helper.getLevel(), helper.absolutePos(controller)), "incomplete structure accepted");
        helper.setBlock(CENTER, Blocks.AIR);
        helper.succeed();
    }

    /** Head forged with a socket, then fixed on a wooden stick for one ingot of molten metal. */
    @GameTest(template = EMPTY, timeoutTicks = 900)
    public static void grinderNeedsASocketThenAssemblesTheTool(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))) {
            int distance = pos.distManhattan(CENTER);
            helper.setBlock(pos, (distance == 1 ? ModBlocks.GRINDER_CASING_BLOCK : ModBlocks.GRINDER_FRAME_BLOCK).get());
        }
        BlockPos controller = CENTER.relative(Direction.NORTH);
        helper.setBlock(controller, ModBlocks.GRINDER_BLOCK.get());
        helper.setBlock(CENTER, Blocks.LAVA);
        GrinderBlockEntity grinder = (GrinderBlockEntity) helper.getBlockEntity(controller);
        GrindingRecipe recipe = GrinderRecipes.grinding(helper.getLevel(), stack(ModItems.SWORD_PATTERN), GrinderMetal.PALADIUM);
        grinder.items.setStackInSlot(GrinderBlockEntity.INPUT, new ItemStack(ModItems.PALADIUM_INGOT.get(), recipe.cost() + 1));
        grinder.items.setStackInSlot(GrinderBlockEntity.PATTERN, stack(ModItems.SWORD_PATTERN));
        int melted = (recipe.cost() + 2) * GrinderBlockEntity.MELT_TICKS, forged = GrinderBlockEntity.CRAFT_TICKS + 10;
        helper.runAfterDelay(melted + forged, () -> {
            check(grinder.items.getStackInSlot(GrinderBlockEntity.OUTPUT).isEmpty(), "forged without a socket");
            grinder.items.setStackInSlot(GrinderBlockEntity.SOCKET, stack(ModItems.SOCKET));
        });
        helper.runAfterDelay(melted + 2 * forged, () -> {
            ItemStack head = grinder.items.getStackInSlot(GrinderBlockEntity.OUTPUT);
            check(ItemStack.isSameItem(head, recipe.result()), "forged: " + head);
            check(!grinder.items.getStackInSlot(GrinderBlockEntity.SOCKET).isEmpty(), "socket used up");
            check(grinder.data.get(0) == 1, "metal left: " + grinder.data.get(0));
            grinder.items.setStackInSlot(GrinderBlockEntity.OUTPUT, ItemStack.EMPTY);
            grinder.items.setStackInSlot(GrinderBlockEntity.PATTERN, head.copy());
            grinder.items.setStackInSlot(GrinderBlockEntity.SOCKET, stack(ModItems.IRON_STICK));
        });
        helper.runAfterDelay(melted + 2 * forged + GrinderBlockEntity.ASSEMBLE_TICKS + 10, () -> {
            check(grinder.items.getStackInSlot(GrinderBlockEntity.OUTPUT).is(ModItems.PALADIUM_SWORD.get()), "assembled: " + grinder.items.getStackInSlot(GrinderBlockEntity.OUTPUT));
            check(grinder.data.get(0) == 0, "assembly was free");
            helper.setBlock(CENTER, Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void modifiersHaveALimit(GameTestHelper helper) {
        ItemStack hammer = stack(ModItems.PALADIUM_HAMMER), broadsword = stack(ModItems.PALADIUM_BROADSWORD);
        check(add(hammer, Modifier.SMELT) == 1 && add(hammer, Modifier.MORE_UPGRADE) == 2 && add(hammer, Modifier.FORTUNE) == 3, "limits");
        check(add(hammer, Modifier.SPEED) == 1 && Modifiers.used(hammer) == Modifiers.MAX_SLOTS, "slots");
        check(add(broadsword, Modifier.FORTUNE) == 0 && add(broadsword, Modifier.KNOCKBACK) == 2 && add(broadsword, Modifier.FLAME) == 1, "broadsword");
        check(add(stack(ModItems.PALADIUM_SWORD), Modifier.FLAME) == 0, "sword");
        helper.succeed();
    }

    /** Adds as many as the tool takes. */
    private static int add(ItemStack tool, Modifier modifier) {
        int added = 0;
        while (Modifiers.canAdd(tool, modifier)) {
            Modifiers.add(tool, modifier);
            added++;
        }
        return added;
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void furnaceSmeltsAndKeepsExperience(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.PALADIUM_FURNACE.get());
        PalafurnaceBlockEntity furnace = (PalafurnaceBlockEntity) helper.getBlockEntity(CENTER);
        furnace.setItem(PalafurnaceBlockEntity.SLOT_INPUT, new ItemStack(Items.RAW_GOLD, 2));
        furnace.setItem(PalafurnaceBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL));
        furnace.setItem(PalafurnaceBlockEntity.SLOT_UPGRADE, stack(ModItems.FURNACE_UPGRADE));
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
        player.setItemSlot(EquipmentSlot.FEET, stack(ModItems.GREEN_PALADIUM_BOOTS));
        armourTick(player);
        check(player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 1, "the boots do not give Speed II");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        armourTick(player);
        MobEffectInstance speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
        check(speed != null && speed.getAmplifier() == 0 && speed.getDuration() > 2000, "potion lost: " + speed);
        player.removeAllEffects();

        player.setItemSlot(EquipmentSlot.FEET, stack(ModItems.GREEN_PALADIUM_BOOTS));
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
