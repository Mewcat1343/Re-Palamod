package net.mew.repalamod.gametest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITagManager;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Writes every observable property of the mod's blocks, items and recipes to "run/registry-snapshot.json".
 * Comparing the file before and after a refactoring shows exactly what players would notice.
 */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class RegistrySnapshot {
    private static final String MOD = "repalamod";
    private static final int LOOT_ROLLS = 60;
    private static final BlockPos CENTER = new BlockPos(4, 4, 4);

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void writeSnapshot(GameTestHelper helper) throws IOException {
        JsonObject json = new JsonObject();
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CENTER);

        TreeMap<String, Block> blocks = new TreeMap<>();
        ForgeRegistries.BLOCKS.getEntries().forEach(e -> {
            if (e.getKey().location().getNamespace().equals(MOD)) blocks.put(e.getKey().location().getPath(), e.getValue());
        });
        JsonObject blockJson = new JsonObject();
        blocks.forEach((id, block) -> blockJson.add(id, block(block, level, pos)));
        json.add("blocks", blockJson);

        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
        TreeMap<String, Item> items = new TreeMap<>();
        ForgeRegistries.ITEMS.getEntries().forEach(e -> {
            if (e.getKey().location().getNamespace().equals(MOD)) items.put(e.getKey().location().getPath(), e.getValue());
        });
        JsonObject itemJson = new JsonObject();
        items.forEach((id, item) -> itemJson.add(id, item(item)));
        json.add("items", itemJson);

        JsonArray tabs = new JsonArray();
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab == level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB).get(CreativeModeTabs.SEARCH)) continue;
            for (ItemStack stack : tab.getDisplayItems()) {
                if (id(stack).startsWith(MOD)) tabs.add(tab.getDisplayName().getString() + ": " + id(stack));
            }
        }
        json.add("tabs", tabs);

        TreeSet<String> recipes = new TreeSet<>();
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe.getId().getNamespace().equals(MOD)) recipes.add(recipe(recipe, level));
        }
        json.add("recipes", list(recipes));

        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        Files.writeString(Path.of("registry-snapshot.json"), gson.toJson(json));
        helper.setBlock(CENTER, Blocks.AIR);
        helper.succeed();
    }

    private static JsonObject block(Block block, ServerLevel level, BlockPos pos) {
        JsonObject json = new JsonObject();
        BlockState state = block.defaultBlockState();
        json.addProperty("state", state.toString().replaceAll("^Block\\{[^}]*}", ""));
        json.addProperty("states", block.getStateDefinition().getPossibleStates().size());
        json.addProperty("hardness", state.getDestroySpeed(level, pos));
        json.addProperty("resistance", block.getExplosionResistance());
        json.addProperty("needsTool", state.requiresCorrectToolForDrops());
        json.addProperty("sound", sound(state.getSoundType()));
        json.addProperty("color", state.getMapColor(level, pos).id);
        json.addProperty("instrument", state.instrument().getSerializedName());
        json.addProperty("light", block.getStateDefinition().getPossibleStates().stream().mapToInt(BlockState::getLightEmission).max().orElse(0));
        json.addProperty("shape", state.getShape(level, pos).toAabbs().toString());
        json.addProperty("collision", state.getCollisionShape(level, pos).toAabbs().toString());
        json.addProperty("visual", state.getVisualShape(level, pos, net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty());
        json.addProperty("flags", "occlude=" + state.canOcclude() + " skylight=" + state.propagatesSkylightDown(level, pos)
                + " lightBlock=" + state.getLightBlock(level, pos) + " conductor=" + state.isRedstoneConductor(level, pos)
                + " suffocating=" + state.isSuffocating(level, pos) + " viewBlocking=" + state.isViewBlocking(level, pos)
                + " replaceable=" + state.canBeReplaced() + " push=" + state.getPistonPushReaction()
                + " lavaIgnites=" + state.ignitedByLava() + " solid=" + state.isSolid() + " ticking=" + state.isRandomlyTicking()
                + " offset=" + state.hasOffsetFunction() + " friction=" + block.getFriction());
        json.addProperty("fire", state.getFlammability(level, pos, Direction.UP) + "/" + state.getFireSpreadSpeed(level, pos, Direction.UP));
        if (block instanceof FlowerBlock flower) {
            json.addProperty("stew", flower.getSuspiciousEffect().getDescriptionId() + " " + flower.getEffectDuration());
        }
        RandomSource random = RandomSource.create(1);
        int min = Integer.MAX_VALUE, max = 0;
        for (int i = 0; i < 4000; i++) {
            int xp = block.getExpDrop(state, level, random, pos, 0, 0);
            min = Math.min(min, xp);
            max = Math.max(max, xp);
        }
        json.addProperty("xp", min + "-" + max);
        json.add("tags", tags(ForgeRegistries.BLOCKS.tags(), block));

        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        BlockState stripped = state.getToolModifiedState(new UseOnContext(level, player, InteractionHand.MAIN_HAND, axe, hit), ToolActions.AXE_STRIP, true);
        if (stripped != null) json.addProperty("strip", stripped.toString());

        if (!(state.getFluidState().isEmpty())) return json;
        JsonArray placement = new JsonArray();
        if (block.asItem() instanceof BlockItem) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            for (float yaw : new float[] {0, 90, 180, 270}) {
                for (Direction face : Direction.values()) {
                    player.setYRot(yaw);
                    player.setXRot(0);
                    BlockPlaceContext context = new BlockPlaceContext(level, player, InteractionHand.MAIN_HAND, new ItemStack(block),
                            new BlockHitResult(Vec3.atCenterOf(pos).relative(face.getOpposite(), 0.5), face, pos, false));
                    BlockState placed = block.getStateForPlacement(context);
                    placement.add(placed == null ? "none" : placed.toString().replaceAll("^Block\\{[^}]*}", ""));
                }
            }
        }
        if (block.getStateDefinition().getPossibleStates().size() > 1) json.add("placement", placement);

        JsonObject loot = new JsonObject();
        if (block.getLootTable() != BuiltInLootTables.EMPTY) {
            ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
            silk.enchant(Enchantments.SILK_TOUCH, 1);
            ItemStack fortune = new ItemStack(Items.DIAMOND_PICKAXE);
            fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);
            loot.addProperty("hand", drops(state, level, pos, ItemStack.EMPTY));
            loot.addProperty("silk", drops(state, level, pos, silk));
            loot.addProperty("fortune", drops(state, level, pos, fortune));
            loot.addProperty("shears", drops(state, level, pos, new ItemStack(Items.SHEARS)));
        }
        json.add("loot", loot);
        StringBuilder tools = new StringBuilder();
        for (Item tool : List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE,
                Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE)) {
            ItemStack stack = new ItemStack(tool);
            tools.append(tool).append('=').append(stack.isCorrectToolForDrops(state)).append('/').append(stack.getDestroySpeed(state)).append(' ');
        }
        json.addProperty("tools", tools.toString().trim());
        return json;
    }

    /** Only names what can drop: random amounts are not stable between two runs. */
    private static String drops(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool) {
        TreeSet<String> seen = new TreeSet<>();
        for (int i = 0; i < LOOT_ROLLS; i++) {
            for (ItemStack stack : Block.getDrops(state, level, pos, null, null, tool)) {
                if (state.is(net.minecraft.tags.BlockTags.LEAVES) && !stack.is(state.getBlock().asItem())) continue;
                seen.add(id(stack) + " x" + stack.getCount());
            }
        }
        return seen.toString();
    }

    private static JsonObject item(Item item) {
        JsonObject json = new JsonObject();
        ItemStack stack = new ItemStack(item);
        json.addProperty("stack", stack.getMaxStackSize());
        json.addProperty("rarity", stack.getRarity().name());
        json.addProperty("block", item instanceof BlockItem);
        json.addProperty("durability", stack.getMaxDamage());
        json.addProperty("enchantValue", stack.getEnchantmentValue());
        json.addProperty("enchantable", stack.isEnchantable());
        json.addProperty("foil", stack.hasFoil());
        json.addProperty("burn", ForgeHooks.getBurnTime(stack, RecipeType.SMELTING));
        json.addProperty("use", stack.getUseAnimation() + " " + stack.getUseDuration());
        json.addProperty("remainder", id(stack.getCraftingRemainingItem()));
        json.add("tags", tags(ForgeRegistries.ITEMS.tags(), item));
        FoodProperties food = item.getFoodProperties(stack, null);
        if (food != null) json.addProperty("food", food.getNutrition() + " " + food.getSaturationModifier() + " " + food.canAlwaysEat());
        JsonArray attributes = new JsonArray();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            stack.getAttributeModifiers(slot).entries().stream()
                    .map(e -> slot + " " + e.getKey().getDescriptionId() + " " + Math.round(e.getValue().getAmount() * 1000) / 1000.0)
                    .sorted().forEach(attributes::add);
        }
        json.add("attributes", attributes);
        json.addProperty("speeds", stack.getDestroySpeed(Blocks.STONE.defaultBlockState()) + " " + stack.getDestroySpeed(Blocks.DIRT.defaultBlockState())
                + " " + stack.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) + " obsidian=" + stack.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState())
                + " debris=" + stack.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()));
        TreeSet<String> repair = new TreeSet<>();
        if (stack.getMaxDamage() > 0) {
            for (Item other : ForgeRegistries.ITEMS) {
                if (item.isValidRepairItem(stack, new ItemStack(other))) repair.add(id(new ItemStack(other)));
            }
        }
        json.add("repair", list(repair));
        if (item instanceof ArmorItem armor) {
            json.addProperty("armor", armor.getEquipmentSlot() + " " + armorTexture(armor, stack)
                    + " " + armor.getEquipSound().getLocation());
        }
        if (item instanceof RecordItem record) {
            json.addProperty("record", record.getAnalogOutput() + " " + record.getLengthInTicks() + " " + record.getSound().getLocation());
        }
        for (String getter : List.of("storageSlots", "ringSlots", "color", "maxBlocks", "getPower", "getExtraKnockback", "areaSize")) {
            try {
                Method method = item.getClass().getMethod(getter);
                json.addProperty(getter, String.valueOf(method.invoke(item)));
            } catch (ReflectiveOperationException ignored) {
                // This item has no such value.
            }
        }
        return json;
    }

    private static String recipe(Recipe<?> recipe, ServerLevel level) {
        List<String> inputs = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            TreeSet<String> options = new TreeSet<>();
            for (ItemStack stack : ingredient.getItems()) options.add(id(stack));
            inputs.add(options.toString());
        }
        String extra = "";
        if (recipe instanceof ShapedRecipe shaped) {
            int width = shaped.getWidth();
            List<String> mirrored = new ArrayList<>();
            for (int i = 0; i < inputs.size(); i++) mirrored.add(inputs.get(i / width * width + width - 1 - i % width));
            // The game accepts the mirrored pattern too: keep a single form.
            if (mirrored.toString().compareTo(inputs.toString()) < 0) inputs = mirrored;
            extra = " " + width + "x" + shaped.getHeight();
        } else {
            inputs.sort(null);
        }
        if (recipe instanceof AbstractCookingRecipe cooking) extra = " xp=" + cooking.getExperience() + " time=" + cooking.getCookingTime();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        return ForgeRegistries.RECIPE_SERIALIZERS.getKey(recipe.getSerializer()) + " " + id(result) + " x" + result.getCount() + extra + " <- " + inputs;
    }

    private static <T> JsonArray tags(ITagManager<T> manager, T value) {
        TreeSet<String> tags = new TreeSet<>();
        manager.getReverseTag(value).ifPresent(reverse -> reverse.getTagKeys().map(TagKey::location).map(ResourceLocation::toString).forEach(tags::add));
        return list(tags);
    }

    private static JsonArray list(Collection<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private static String sound(SoundType type) {
        return type.getBreakSound().getLocation() + " " + type.getVolume() + " " + type.getPitch();
    }

    private static String id(ItemStack stack) {
        return stack.isEmpty() ? "" : String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    /** Where the game looks for the texture when the item does not choose one itself. */
    private static String armorTexture(ArmorItem armor, ItemStack stack) {
        String chosen = armor.getArmorTexture(stack, null, armor.getEquipmentSlot(), null);
        if (chosen != null) return chosen;
        String[] name = armor.getMaterial().getName().split(":");
        return name[0] + ":textures/models/armor/" + name[1] + "_layer_" + (armor.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.LEGS ? 2 : 1) + ".png";
    }
}
