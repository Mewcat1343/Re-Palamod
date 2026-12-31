package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.lucky.LuckyClient;
import net.mew.repalamod.content.lucky.LuckyBlock;
import net.mew.repalamod.content.lucky.LuckyEvent;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The events that give items: which lucky blocks have them, and how often. */
final class LuckyCategory extends PaladiumCategory<LuckyEvent> {
    static final RecipeType<LuckyEvent> TYPE = RecipeType.create("repalamod", "lucky", LuckyEvent.class);
    private static final int COLUMNS = 5;

    LuckyCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.lucky"), ModBlocks.PALADIUM_LUCKY_BLOCK, 160, 64);
    }

    static List<LuckyEvent> events() {
        return Stream.of(LuckyPool.values()).flatMap(pool -> pool.events().stream()).filter(event -> !event.items().isEmpty()).toList();
    }

    private static List<ItemStack> blocks(LuckyEvent event) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block instanceof LuckyBlock lucky && lucky.pool() == event.pool() && (!lucky.onlyGood() || event.tone() == LuckyEvent.Tone.GOOD)) stacks.add(new ItemStack(block));
        }
        return stacks;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, LuckyEvent event, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, 6, 34).addItemStacks(blocks(event));
        List<ItemStack> gifts = event.gifts();
        for (int i = 0; i < gifts.size(); i++) slot(builder, RecipeIngredientRole.OUTPUT, 62 + i % COLUMNS * 19, (gifts.size() > COLUMNS ? 25 : 34) + i / COLUMNS * 19).addItemStack(gifts.get(i));
    }

    @Override
    public void draw(LuckyEvent event, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        LuckyClient.icon(g, event, 5, 4, 16);
        PaladiumWidgets.fitted(g, event.name(), 26, 5, 128, LuckyClient.color(event));
        PaladiumGui.label(g, Component.literal(String.format(Locale.ROOT, "%.2f%%", 100.0D * event.chance())), 26, 15, PaladiumGui.MUTED);
        PaladiumGui.sprite(g, "arrow_right", 28, 34, 28, 18);
    }
}
