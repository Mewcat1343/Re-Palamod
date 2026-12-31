package net.mew.repalamod.content.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraftforge.common.util.RecipeMatcher;

import java.util.List;

/**
 * Five items around the circle of the Palamachine, in any order. Two kinds: five ingredients give the result, or the
 * first one is a worn item that comes back as new, without its enchantments, at most {@code maxRepairs} times (0: no limit).
 */
public record PalamachineRecipe(ResourceLocation id, NonNullList<Ingredient> ingredients, ItemStack result, boolean repair, int maxRepairs) implements Recipe<Container> {
    public static final int INGREDIENTS = 5;
    private static final String REPAIRS = "repalamod_repairs";

    @Override
    public boolean matches(Container container, Level level) {
        return !result(contents(container)).isEmpty();
    }

    private static List<ItemStack> contents(Container container) {
        List<ItemStack> stacks = NonNullList.create();
        for (int slot = 0; slot < INGREDIENTS; slot++) stacks.add(container.getItem(slot));
        return stacks;
    }

    /** What these five stacks give, or nothing when they do not fit the recipe. */
    public ItemStack result(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
        }
        int[] order = RecipeMatcher.findMatches(stacks, ingredients);
        if (order == null) return ItemStack.EMPTY;
        if (!repair) return result.copy();
        for (int i = 0; i < order.length; i++) {
            if (order[i] == 0) return repaired(stacks.get(i));
        }
        return ItemStack.EMPTY;
    }

    private ItemStack repaired(ItemStack worn) {
        if (!worn.isDamaged() || maxRepairs > 0 && repairs(worn) >= maxRepairs) return ItemStack.EMPTY;
        ItemStack repaired = worn.copyWithCount(1);
        repaired.setDamageValue(0);
        CompoundTag tag = repaired.getOrCreateTag();
        tag.remove(ItemStack.TAG_ENCH);
        tag.remove("RepairCost");
        if (maxRepairs > 0) tag.putInt(REPAIRS, repairs(worn) + 1);
        return repaired;
    }

    public static int repairs(ItemStack stack) {
        return stack.getTag() == null ? 0 : stack.getTag().getInt(REPAIRS);
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess access) {
        return result(contents(container));
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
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
        return MachineRegistry.PALAMACHINE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MachineRegistry.PALAMACHINE_RECIPE.get();
    }

    public static class Serializer implements RecipeSerializer<PalamachineRecipe> {
        @Override
        public PalamachineRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray array = GsonHelper.getAsJsonArray(json, "ingredients");
            if (array.size() != INGREDIENTS) throw new JsonSyntaxException("The Palamachine takes " + INGREDIENTS + " ingredients, not " + array.size());
            NonNullList<Ingredient> ingredients = NonNullList.create();
            for (JsonElement element : array) ingredients.add(Ingredient.fromJson(element));
            boolean repair = GsonHelper.getAsBoolean(json, "repair", false);
            return new PalamachineRecipe(id, ingredients, ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")), repair,
                    GsonHelper.getAsInt(json, "max_repairs", 0));
        }

        @Override
        public PalamachineRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            for (int i = 0; i < INGREDIENTS; i++) ingredients.add(Ingredient.fromNetwork(buffer));
            return new PalamachineRecipe(id, ingredients, buffer.readItem(), buffer.readBoolean(), buffer.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, PalamachineRecipe recipe) {
            for (Ingredient ingredient : recipe.ingredients) ingredient.toNetwork(buffer);
            buffer.writeItem(recipe.result);
            buffer.writeBoolean(recipe.repair);
            buffer.writeVarInt(recipe.maxRepairs);
        }
    }
}
