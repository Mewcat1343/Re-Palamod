package net.mew.repalamod.content.grinder;

import com.google.gson.JsonObject;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** A tool head fixed on a handle in the Grinder. */
public record GrinderAssemblyRecipe(ResourceLocation id, Ingredient head, Ingredient handle, ItemStack result) implements Recipe<Container> {
    @Override
    public boolean matches(Container container, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess access) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return result;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    /** Keeps the recipe out of the vanilla recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GrinderRegistry.ASSEMBLY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return GrinderRegistry.ASSEMBLY.get();
    }

    public static class Serializer implements RecipeSerializer<GrinderAssemblyRecipe> {
        @Override
        public GrinderAssemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new GrinderAssemblyRecipe(id, Ingredient.fromJson(json.get("head")), Ingredient.fromJson(json.get("handle")),
                    ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public GrinderAssemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new GrinderAssemblyRecipe(id, Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer), buffer.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, GrinderAssemblyRecipe recipe) {
            recipe.head.toNetwork(buffer);
            recipe.handle.toNetwork(buffer);
            buffer.writeItem(recipe.result);
        }
    }
}
