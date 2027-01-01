package net.mew.repalamod.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.mew.repalamod.client.screens.CobblebreakerScreen;
import net.mew.repalamod.client.screens.CrusherScreen;
import net.mew.repalamod.client.screens.GrinderScreen;
import net.mew.repalamod.client.screens.PalafurnaceScreen;
import net.mew.repalamod.client.screens.PalamachineScreen;
import net.mew.repalamod.content.furnace.PalafurnaceLayout;
import net.mew.repalamod.content.golem.GolemBlocks;
import net.mew.repalamod.content.grinder.GrinderLayout;
import net.mew.repalamod.content.grinder.GrinderRecipes;
import net.mew.repalamod.content.grinder.GrinderStructure;
import net.mew.repalamod.content.machine.CobblebreakerMenu;
import net.mew.repalamod.content.machine.CrusherBlockEntity;
import net.mew.repalamod.content.machine.CrusherMenu;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

@JeiPlugin
public class RePalamodJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation("repalamod", "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new StructureCategory(gui, StructureCategory.GRINDER, GrinderStructure.SHAPE), new StructureCategory(gui, StructureCategory.GUARDIAN_BOX, GolemBlocks.Box.SHAPE), new GrinderCraftCategory(gui),
                new GrinderAssemblyCategory(gui), new CobblebreakerCategory(gui), new PalamachineCategory(gui), new CrusherCategory(gui), new LuckyCategory(gui));
        Cards.categories(registration, gui);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(StructureCategory.GRINDER, List.of(GrinderStructure.SHAPE));
        registration.addRecipes(StructureCategory.GUARDIAN_BOX, List.of(GolemBlocks.Box.SHAPE));
        registration.addRecipes(CobblebreakerCategory.TYPE, List.of(new CobblebreakerCategory.Page()));
        registration.addRecipes(CrusherCategory.TYPE, List.of(CrusherBlockEntity.Line.values()));
        registration.addRecipes(LuckyCategory.TYPE, LuckyCategory.events());
        Cards.recipes(registration);
        JeiInfo.register(registration);
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        registration.addRecipes(GrinderCraftCategory.TYPE, GrinderRecipes.grinding(level));
        registration.addRecipes(GrinderAssemblyCategory.TYPE, GrinderRecipes.assembly(level));
        registration.addRecipes(PalamachineCategory.TYPE, level.getRecipeManager().getAllRecipesFor(MachineRegistry.PALAMACHINE_RECIPE.get()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(JeiItems.grinder(), StructureCategory.GRINDER, GrinderCraftCategory.TYPE,
                GrinderAssemblyCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GUARDIAN_BOX_BLOCK.get()), StructureCategory.GUARDIAN_BOX);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.COBBLEBREAKER.get()), CobblebreakerCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.PALAMACHINE.get()), PalamachineCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRUSHER.get()), CrusherCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.PALADIUM_LUCKY_BLOCK.get()), LuckyCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.PALADIUM_FURNACE.get()), RecipeTypes.SMELTING);
        Cards.catalysts(registration);
    }

    /** A click on the arrow of a machine opens its recipes. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(GrinderScreen.class, GrinderLayout.ARROW_X, GrinderLayout.OUT_Y, GrinderLayout.ARROW_W, GrinderLayout.ARROW_H,
                GrinderCraftCategory.TYPE, GrinderAssemblyCategory.TYPE, StructureCategory.GRINDER);
        registration.addRecipeClickArea(PalafurnaceScreen.class, PalafurnaceLayout.ARROW_X, PalafurnaceLayout.ARROW_Y, PalafurnaceLayout.ARROW_W, PalafurnaceLayout.ARROW_H, RecipeTypes.SMELTING);
        registration.addRecipeClickArea(CobblebreakerScreen.class, CobblebreakerMenu.INPUT_X - 1, 71, 18, 21, CobblebreakerCategory.TYPE);
        registration.addRecipeClickArea(PalamachineScreen.class, 21, 15, 130, 16, PalamachineCategory.TYPE);
        registration.addRecipeClickArea(CrusherScreen.class, CrusherMenu.INPUT_X, 104, 16, 16, CrusherCategory.TYPE);
    }
}
