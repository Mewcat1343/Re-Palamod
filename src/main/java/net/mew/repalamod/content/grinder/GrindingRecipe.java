package net.mew.repalamod.content.grinder;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;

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

/** Molten metal poured into a pattern: "cost" ingots give the result, and the pattern is kept. */
public record GrindingRecipe(ResourceLocation id, GrinderMetal metal, Ingredient pattern, int cost, ItemStack result) implements Recipe<Container> {
    /** The Grinder checks the pattern itself, together with the content of its tank. */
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
        return GrinderRegistry.GRINDING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return GrinderRegistry.GRINDING.get();
    }

    public static class Serializer implements RecipeSerializer<GrindingRecipe> {
        @Override
        public GrindingRecipe fromJson(ResourceLocation id, JsonObject json) {
            String name = GsonHelper.getAsString(json, "metal");
            GrinderMetal metal = GrinderMetal.byName(name);
            if (metal == null) throw new JsonSyntaxException("Unknown metal: " + name);
            int cost = GsonHelper.getAsInt(json, "cost");
            if (cost < 1 || cost > GrinderBlockEntity.MAX) throw new JsonSyntaxException("Cost out of range: " + cost);
            return new GrindingRecipe(id, metal, Ingredient.fromJson(json.get("pattern")), cost,
                    ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public GrindingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new GrindingRecipe(id, buffer.readEnum(GrinderMetal.class), Ingredient.fromNetwork(buffer), buffer.readVarInt(), buffer.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, GrindingRecipe recipe) {
            buffer.writeEnum(recipe.metal);
            recipe.pattern.toNetwork(buffer);
            buffer.writeVarInt(recipe.cost);
            buffer.writeItem(recipe.result);
        }
    }
}
