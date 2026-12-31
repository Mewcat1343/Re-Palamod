package net.mew.repalamod.content.golem;

import com.google.gson.JsonObject;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** A shaped recipe where the golem of the stone, or of the worn mini golem, passes into the result. */
public class SoulRecipe extends ShapedRecipe {
    private SoulRecipe(ShapedRecipe shaped, ItemStack result) {
        super(shaped.getId(), shaped.getGroup(), shaped.category(), shaped.getWidth(), shaped.getHeight(), shaped.getIngredients(), result);
    }

    private static ItemStack soul(CraftingContainer grid) {
        for (ItemStack stack : grid.getItems()) if (GolemItems.read(stack) != null) return stack;
        return ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return super.matches(grid, level) && !soul(grid).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        ItemStack made = super.assemble(grid, access), soul = soul(grid);
        GolemSheet sheet = GolemItems.read(soul);
        if (sheet == null) return ItemStack.EMPTY;
        if (soul.is(ModItems.MINI_GOLEM.get())) sheet.durability = GolemSheet.DURABILITY;
        return GolemItems.write(made, sheet);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MachineRegistry.SOUL_RECIPE.get();
    }

    public static final class Serializer implements RecipeSerializer<SoulRecipe> {
        private static SoulRecipe of(ShapedRecipe shaped) {
            return new SoulRecipe(shaped, shaped.getResultItem(RegistryAccess.EMPTY));
        }

        @Override
        public SoulRecipe fromJson(ResourceLocation id, JsonObject json) {
            return of(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
        }

        @Override
        public SoulRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return of(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, SoulRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
        }
    }
}
