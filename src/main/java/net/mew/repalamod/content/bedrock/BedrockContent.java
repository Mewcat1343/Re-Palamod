package net.mew.repalamod.content.bedrock;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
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
import java.util.Set;

/**
 * What Paladium Bedrock has and Paladium Java has not. When the world does not want it, none of it generates, is crafted
 * or is found, and the particles of the Java edition take the place of the nuggets.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class BedrockContent {
    /** Both would be crafted from one ingot. */
    private static final Set<ResourceLocation> TWINS = Set.of(RepalamodMod.id("amethyst_particles"), RepalamodMod.id("titane_particles"), RepalamodMod.id("paladium_particles"));
    /** Each item, and what the world gives in its place: null for nothing. */
    private static final Map<Item, Item> ITEMS = new IdentityHashMap<>();

    private BedrockContent() {}

    private static Map<Item, Item> items() {
        if (ITEMS.isEmpty()) {
            put(ModItems.AMETHYST_PARTICLES, ModItems.AMETHYST_NUGGET, ModItems.RAW_AMETHYST_NUGGET, ModBlocks.AMETHYST_NUGGET_ORE, ModBlocks.DEEPSLATE_AMETHYST_NUGGET_ORE);
            put(ModItems.TITANE_PARTICLES, ModItems.TITANE_NUGGET, ModItems.RAW_TITANE_NUGGET, ModBlocks.TITANE_NUGGET_ORE, ModBlocks.DEEPSLATE_TITANE_NUGGET_ORE);
            put(ModItems.PALADIUM_PARTICLES, ModItems.PALADIUM_NUGGET, ModItems.RAW_PALADIUM_NUGGET, ModBlocks.PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_PALADIUM_NUGGET_ORE,
                    ModItems.GREEN_PALADIUM_NUGGET, ModItems.RAW_GREEN_PALADIUM_NUGGET, ModBlocks.GREEN_PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_NUGGET_ORE);
            put(ModBlocks.AMETHYST_ORE, ModItems.RAW_AMETHYST);
            put(ModBlocks.TITANE_ORE, ModItems.RAW_TITANE);
            put(ModBlocks.PALADIUM_ORE, ModItems.RAW_PALADIUM);
            put(ModBlocks.GREEN_PALADIUM_ORE, ModItems.RAW_GREEN_PALADIUM);
            put(ModBlocks.INVOKER_ORE, ModItems.RAW_INVOKER_STONE);
            put(ModItems.DOUBLE_XP_POTION, ModItems.POWER_POTION);
            put(null, ModItems.RAW_INVOKER_STONE_NUGGET, ModItems.INVOKER_NUGGET, ModBlocks.UNSTABLE_ORE, ModBlocks.XP_ORE, ModBlocks.DEEPSLATE_XP_ORE, ModBlocks.DEEPSLATE_RANDOM_ORE);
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
        return profile.is(Toggle.BEDROCK_CONTENT) || !has(item);
    }

    /** What the world gives for this stack: itself, its twin of the Java edition, or nothing. */
    public static ItemStack of(ItemStack stack) {
        if (allows(Profiles.server(), stack.getItem())) return stack;
        Item instead = items().get(stack.getItem());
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
        server.getRecipeManager().replaceRecipes(edit(server.getRecipeManager().getRecipes(), Profiles.server(), server.registryAccess()));
    }

    public static List<Recipe<?>> edit(Iterable<Recipe<?>> recipes, Profile profile, RegistryAccess registries) {
        boolean on = profile.is(Toggle.BEDROCK_CONTENT);
        List<Recipe<?>> kept = new ArrayList<>();
        for (Recipe<?> recipe : recipes) {
            if (on ? !TWINS.contains(recipe.getId()) : !recipe.getId().getNamespace().equals(RepalamodMod.MODID) || adapt(recipe, registries)) kept.add(recipe);
        }
        return kept;
    }

    /** False when nothing is left of the recipe: it gives, melts or packs something that does not exist here. */
    private static boolean adapt(Recipe<?> recipe, RegistryAccess registries) {
        if (has(recipe.getResultItem(registries).getItem())) return false;
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        boolean only = !ingredients.isEmpty() && ingredients.stream().allMatch(ingredient -> ingredient.isEmpty() || Arrays.stream(ingredient.getItems()).allMatch(stack -> has(stack.getItem())));
        if (only) return false;
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack[] accepted = ingredients.get(i).getItems();
            if (Arrays.stream(accepted).noneMatch(stack -> has(stack.getItem()))) continue;
            ItemStack[] now = Arrays.stream(accepted).map(stack -> has(stack.getItem()) && items().get(stack.getItem()) != null ? new ItemStack(items().get(stack.getItem())) : stack).filter(stack -> !has(stack.getItem())).toArray(ItemStack[]::new);
            if (now.length == 0) return false;
            ingredients.set(i, Ingredient.of(now));
        }
        return true;
    }
}
