package net.mew.repalamod.content.bedrock;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.OptionalContent;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What Paladium Bedrock has and Paladium Java has not. When the world does not want it, none of it generates, is crafted
 * or is found, and the particles of the Java edition take the place of the nuggets. When it does, the nuggets take the place
 * of these particles.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class BedrockContent {
    /** Each item, and what the world gives in its place: null for nothing. */
    private static final Map<Item, Item> ITEMS = new IdentityHashMap<>();
    /** The other way round: what only the Java edition has. */
    private static final Map<Item, Item> TWINS = new IdentityHashMap<>();

    private static final Map<Boolean, Map<Item, Item>> WITHOUT_CAVES = new ConcurrentHashMap<>();

    /** The recipes of this world, those of the corruption included. */
    private static List<Recipe<?>> loaded = List.of();

    private BedrockContent() {}

    private static Map<Item, Item> items() {
        if (ITEMS.isEmpty()) {
            put(ModItems.AMETHYST_PARTICLES, ModItems.AMETHYST_NUGGET, ModItems.RAW_AMETHYST_NUGGET, ModBlocks.AMETHYST_NUGGET_ORE, ModBlocks.DEEPSLATE_AMETHYST_NUGGET_ORE);
            put(ModItems.TITANE_PARTICLES, ModItems.TITANE_NUGGET, ModItems.RAW_TITANE_NUGGET, ModBlocks.TITANE_NUGGET_ORE, ModBlocks.DEEPSLATE_TITANE_NUGGET_ORE);
            put(ModItems.PALADIUM_PARTICLES, ModItems.PALADIUM_NUGGET, ModItems.RAW_PALADIUM_NUGGET, ModBlocks.PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_PALADIUM_NUGGET_ORE);
            put(ModItems.GREEN_PALADIUM_PARTICLES, ModItems.GREEN_PALADIUM_NUGGET, ModItems.RAW_GREEN_PALADIUM_NUGGET, ModBlocks.GREEN_PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_NUGGET_ORE);
            put(ModItems.ENDIUM_FRAGMENT, ModItems.ENDIUM_PARTICLE);
            put(ModBlocks.AMETHYST_ORE, ModItems.RAW_AMETHYST);
            put(ModBlocks.TITANE_ORE, ModItems.RAW_TITANE);
            put(ModBlocks.PALADIUM_ORE, ModItems.RAW_PALADIUM);
            put(ModBlocks.GREEN_PALADIUM_ORE, ModItems.RAW_GREEN_PALADIUM);
            put(ModBlocks.INVOKER_ORE, ModItems.RAW_INVOKER_STONE);
            put(ModItems.DOUBLE_XP_POTION, ModItems.POWER_POTION);
            put(null, ModItems.RAW_INVOKER_STONE_NUGGET, ModItems.INVOKER_NUGGET, ModBlocks.UNSTABLE_ORE, ModBlocks.XP_ORE, ModBlocks.DEEPSLATE_XP_ORE, ModBlocks.DEEPSLATE_RANDOM_ORE);
            put(null, ModItems.GREEN_PALADIUM_FASTSWORD, ModItems.GREEN_PALADIUM_BROADSWORD, ModItems.GREEN_PALADIUM_HAMMER, ModItems.GREEN_PALADIUM_EXCAVATOR, ModItems.GREEN_PALADIUM_BUILDER_WAND, ModItems.GREEN_PALADIUM_BACKPACK,
                    ModItems.GREEN_PALADIUM_FASTSWORD_HEAD, ModItems.GREEN_PALADIUM_BROADSWORD_HEAD, ModItems.GREEN_PALADIUM_HAMMER_HEAD, ModItems.GREEN_PALADIUM_EXCAVATOR_HEAD);
            put(null, ModItems.PROTOTYPE_ARMOR.toArray(RegistryObject[]::new));
        }
        return ITEMS;
    }

    @SafeVarargs
    private static void put(@Nullable RegistryObject<? extends ItemLike> instead, RegistryObject<? extends ItemLike>... items) {
        for (RegistryObject<? extends ItemLike> item : items) ITEMS.put(item.get().asItem(), instead == null ? null : instead.get().asItem());
    }

    public static boolean has(ItemLike item) {
        return items().containsKey(item.asItem());
    }

    /** Whether the world shows and gives this item. */
    public static boolean allows(Profile profile, ItemLike item) {
        return OptionalContent.allows(profile, item) && !others(profile).containsKey(item.asItem());
    }

    /** What this world does not have: that of the other edition, and the gear of Fallendor where there are no such caves. */
    private static Map<Item, Item> others(Profile profile) {
        boolean bedrock = profile.is(Toggle.BEDROCK_CONTENT);
        if (profile.is(Toggle.FALLENDOR)) return edition(bedrock);
        return WITHOUT_CAVES.computeIfAbsent(bedrock, key -> {
            Map<Item, Item> all = new IdentityHashMap<>(edition(key));
            for (RegistryObject<? extends ItemLike> item : List.of(ModItems.GAS_MASK, ModItems.FILTER, ModItems.DIVING_HELMET, ModItems.DIVING_CHESTPLATE, ModItems.DIVING_LEGGINGS, ModItems.DIVING_BOOTS, ModItems.OXYGEN_BOTTLE,
                    ModItems.THERMAL_HELMET, ModItems.THERMAL_CHESTPLATE, ModItems.THERMAL_LEGGINGS, ModItems.THERMAL_BOOTS, ModItems.COOLANT_CELL, ModBlocks.GEODE_CRACKER, ModBlocks.GEODE_CRUSHER, ModBlocks.CAVE_CHEST,
                    ModItems.PRODUCTION_MODULE, ModItems.STORAGE_MODULE, ModItems.LOOT_MODULE, ModItems.COMMON_GEODE, ModItems.RARE_GEODE, ModItems.EPIC_GEODE, ModItems.LEGENDARY_GEODE,
                    ModItems.OPENED_COMMON_GEODE, ModItems.OPENED_RARE_GEODE, ModItems.OPENED_EPIC_GEODE, ModItems.OPENED_LEGENDARY_GEODE)) all.put(item.get().asItem(), null);
            return all;
        });
    }

    private static Map<Item, Item> edition(boolean bedrock) {
        if (!bedrock) return items();
        if (TWINS.isEmpty()) {
            TWINS.put(ModItems.AMETHYST_PARTICLES.get(), ModItems.AMETHYST_NUGGET.get());
            TWINS.put(ModItems.TITANE_PARTICLES.get(), ModItems.TITANE_NUGGET.get());
            TWINS.put(ModItems.PALADIUM_PARTICLES.get(), ModItems.PALADIUM_NUGGET.get());
            TWINS.put(ModItems.GREEN_PALADIUM_PARTICLES.get(), ModItems.GREEN_PALADIUM_NUGGET.get());
        }
        return TWINS;
    }

    /** What the world gives for this stack: itself, its twin of the other edition, or nothing. */
    public static ItemStack of(ItemStack stack) {
        return of(Profiles.server(), stack);
    }

    public static ItemStack of(Profile profile, ItemStack stack) {
        if (!OptionalContent.allows(profile, stack.getItem())) return ItemStack.EMPTY;
        if (allows(profile, stack.getItem())) return stack;
        Item instead = others(profile).get(stack.getItem());
        return instead == null ? ItemStack.EMPTY : new ItemStack(instead, stack.getCount());
    }

    // --- Recipes -----------------------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onStart(ServerStartingEvent event) {
        apply(event.getServer());
    }

    /** Without a player, this is a /reload: the recipes are new again, and not sent yet. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onReload(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) apply(event.getPlayerList().getServer());
    }

    private static void apply(MinecraftServer server) {
        loaded = edit(server.getRecipeManager().getRecipes(), Profiles.server(), server.registryAccess());
        server.getRecipeManager().replaceRecipes(OptionalContent.recipes(loaded, Profiles.server(), server.registryAccess()));
    }

    /** The corruption begins or ends in a running world: its recipes come or go, without reading the others again. */
    public static void onCorruption(MinecraftServer server) {
        server.getRecipeManager().replaceRecipes(OptionalContent.recipes(loaded, Profiles.server(), server.registryAccess()));
        ClientboundUpdateRecipesPacket packet = new ClientboundUpdateRecipesPacket(server.getRecipeManager().getRecipes());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(packet);
            player.getRecipeBook().sendInitialRecipeBook(player);
        }
    }

    public static List<Recipe<?>> edit(Iterable<Recipe<?>> recipes, Profile profile, RegistryAccess registries) {
        Map<Item, Item> others = others(profile);
        List<Recipe<?>> kept = new ArrayList<>();
        for (Recipe<?> recipe : recipes) if (!recipe.getId().getNamespace().equals(RepalamodMod.MODID) || adapt(recipe, registries, others)) kept.add(recipe);
        return kept;
    }

    /** False when nothing is left of the recipe: it gives, melts or packs something that does not exist here. */
    private static boolean adapt(Recipe<?> recipe, RegistryAccess registries, Map<Item, Item> others) {
        if (others.containsKey(recipe.getResultItem(registries).getItem())) return false;
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        boolean only = !ingredients.isEmpty() && ingredients.stream().allMatch(ingredient -> ingredient.isEmpty() || Arrays.stream(ingredient.getItems()).allMatch(stack -> others.containsKey(stack.getItem())));
        if (only) return false;
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack[] accepted = ingredients.get(i).getItems();
            if (Arrays.stream(accepted).noneMatch(stack -> others.containsKey(stack.getItem()))) continue;
            ItemStack[] now = Arrays.stream(accepted).map(stack -> others.get(stack.getItem()) != null ? new ItemStack(others.get(stack.getItem())) : stack).filter(stack -> !others.containsKey(stack.getItem())).toArray(ItemStack[]::new);
            if (now.length == 0) return false;
            ingredients.set(i, Ingredient.of(now));
        }
        return true;
    }
}
