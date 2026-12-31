package net.mew.repalamod.content.block;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;

/**
 * The woods of the mod are in the vanilla tags, so vanilla recipes accept them. When the profile says no, they are taken
 * out of the vanilla crafting recipes as soon as these are loaded; the tags, which other things rely on, do not change.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class ModdedWood {
    private ModdedWood() {}

    @SubscribeEvent
    public static void onStart(ServerStartingEvent event) {
        apply(event.getServer());
    }

    /** Without a player, this is a /reload: the recipes are new again, and not sent yet. */
    @SubscribeEvent
    public static void onReload(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) apply(event.getPlayerList().getServer());
    }

    private static void apply(MinecraftServer server) {
        if (Profiles.server().is(Toggle.MODDED_WOOD)) return;
        for (CraftingRecipe recipe : server.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (recipe.getId().getNamespace().equals("minecraft")) removeFrom(recipe);
        }
    }

    public static void removeFrom(CraftingRecipe recipe) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack[] accepted = ingredients.get(i).getItems();
            ItemStack[] kept = Arrays.stream(accepted).filter(stack -> !ours(stack)).toArray(ItemStack[]::new);
            if (kept.length > 0 && kept.length < accepted.length) ingredients.set(i, Ingredient.of(kept));
        }
    }

    private static boolean ours(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(RepalamodMod.MODID);
    }
}
