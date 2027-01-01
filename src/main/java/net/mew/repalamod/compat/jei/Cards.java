package net.mew.repalamod.compat.jei;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.mew.repalamod.content.alchemy.Alchemy;
import net.mew.repalamod.content.alchemy.CauldronCrafts;
import net.mew.repalamod.content.alchemy.Glueball;
import net.mew.repalamod.content.alchemy.Sap;
import net.mew.repalamod.content.furnace.PalafurnaceBoosts;
import net.mew.repalamod.content.portal.PortalMetal;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The pages of the cauldron, the portals, the anvils and the palafurnace. */
final class Cards {
    static final RecipeType<Card> CAULDRON = Card.Category.type("cauldron"), PORTAL = Card.Category.type("portal"), ANVIL = Card.Category.type("metal_anvil"), FURNACE = Card.Category.type("palafurnace"), FINDER = Card.Category.type("home_finder");
    private static final int GREY = PaladiumCategory.GREY, RED = PaladiumCategory.RED, GREEN = PaladiumCategory.GREEN;

    private Cards() {}

    static void categories(IRecipeCategoryRegistration registration, IGuiHelper gui) {
        registration.addRecipeCategories(new Card.Category(gui, CAULDRON, ModBlocks.CAULDRON_CORE, 168, 76), new Card.Category(gui, PORTAL, ModBlocks.PALADIUM_PORTAL_BLOCK, 176, 90),
                new Card.Category(gui, ANVIL, ModBlocks.PALADIUM_ANVIL, 150, 58), new Card.Category(gui, FURNACE, ModBlocks.PALADIUM_FURNACE, 150, 62), new Card.Category(gui, FINDER, ModBlocks.HOME_FINDER, 176, 96));
    }

    static void recipes(IRecipeRegistration registration) {
        registration.addRecipes(CAULDRON, cauldron());
        registration.addRecipes(PORTAL, portals());
        registration.addRecipes(ANVIL, List.of(anvil(ModBlocks.AMETHYST_ANVIL, 25, 60), anvil(ModBlocks.TITANE_ANVIL, 50, 120), anvil(ModBlocks.PALADIUM_ANVIL, 75, 0)));
        registration.addRecipes(FURNACE, furnace());
        registration.addRecipes(FINDER, List.of(finder()));
    }

    static void catalysts(IRecipeCatalystRegistration registration) {
        for (var block : List.of(ModBlocks.CAULDRON_CORE, ModBlocks.CAULDRON_CASING)) registration.addRecipeCatalyst(new ItemStack(block.get()), CAULDRON);
        for (var block : List.of(ModBlocks.AMETHYST_PORTAL_BLOCK, ModBlocks.TITANE_PORTAL_BLOCK, ModBlocks.PALADIUM_PORTAL_BLOCK, ModBlocks.ENDIUM_PORTAL_BLOCK)) registration.addRecipeCatalyst(new ItemStack(block.get()), PORTAL);
        for (var block : List.of(ModBlocks.AMETHYST_ANVIL, ModBlocks.TITANE_ANVIL, ModBlocks.PALADIUM_ANVIL)) registration.addRecipeCatalyst(new ItemStack(block.get()), ANVIL, RecipeTypes.ANVIL);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.PALADIUM_FURNACE.get()), FURNACE, RecipeTypes.FUELING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.HOME_FINDER.get()), FINDER);
    }

    private static ItemStack flask(Sap sap) {
        ItemStack flask = new ItemStack(ModItems.FLASK_BOTTLE.get());
        FlaskItem.fill(flask, new FluidStack(sap.fluid(), FlaskItem.CAPACITY), false);
        return flask;
    }

    private static List<Card> cauldron() {
        List<Card> cards = new ArrayList<>();
        // how it is built: four casings around the core, a tank on one of them, a flame below
        cards.add(new Card().block(24, 22, ModBlocks.PALADIUM_TANK.get()).block(24, 38, ModBlocks.CAULDRON_CASING.get()).block(40, 38, ModBlocks.CAULDRON_CORE.get()).block(56, 38, ModBlocks.CAULDRON_CASING.get()).block(40, 54, Items.MAGMA_BLOCK)
                .text(0, 4, 168, RED, "cauldron.structure").text(80, 24, 88, GREY, "cauldron.tank").text(80, 40, 88, GREY, "cauldron.casing").text(80, 56, 88, GREY, "cauldron.heat"));
        Sap sap = Sap.MAPLE;
        ItemStack[] liquids = {new ItemStack(Items.WATER_BUCKET), new ItemStack(ModItems.ANGELIC_WATER_BUCKET.get()), new ItemStack(ModItems.SULFURIC_WATER_BUCKET.get()), flask(sap)};
        Alchemy.Base[] bases = {Alchemy.Base.WATER, Alchemy.Base.ANGELIC, Alchemy.Base.SULFURIC, Alchemy.Base.SAP};
        for (Item flower : Alchemy.essences().keySet()) {
            Card card = new Card().in(8, 30, flower).in(28, 30, new ItemStack(Items.GLASS_BOTTLE, 3)).arrow(52, 30).text(84, 2, 84, GREY, "cauldron.liquid").text(0, 66, 168, GREY, "cauldron.flowers").text(0, 2, 80, GREY, "cauldron.elixir");
            for (int i = 0; i < 4; i++) card.in(85 + i * 20, 14, liquids[i]).out(85 + i * 20, 40, Alchemy.brew(List.of(new ItemStack(flower)), bases[i]).copyWithCount(3));
            cards.add(card);
        }
        for (Glueball ball : Glueball.values()) {
            Card card = new Card().in(8, 28, flask(ball.first)).in(54, 28, ModItems.GLUEBALL_PATTERN.get()).arrow(80, 28).out(116, 28, new ItemStack(ball.item())).text(0, 4, 168, GREY, "cauldron.glueball").text(0, 56, 168, GREY, "cauldron.pattern");
            if (ball.second != null) card.in(28, 28, flask(ball.second));
            cards.add(card);
        }
        for (CauldronCrafts.Craft craft : CauldronCrafts.all()) {
            Card card = new Card().arrow(80, 28).out(116, 28, craft.result()).text(0, 4, 168, GREY, "cauldron.thrown");
            for (int i = 0; i < craft.thrown().size(); i++) card.in(20 + i * 22, 28, craft.thrown().get(i));
            cards.add(card);
        }
        return cards;
    }

    private static List<Card> portals() {
        List<Card> cards = new ArrayList<>();
        for (PortalMetal metal : PortalMetal.values()) {
            boolean endium = metal == PortalMetal.ENDIUM;
            Block frame = (switch (metal) {
                case AMETHYST -> ModBlocks.AMETHYST_PORTAL_BLOCK;
                case TITANE -> ModBlocks.TITANE_PORTAL_BLOCK;
                case PALADIUM -> ModBlocks.PALADIUM_PORTAL_BLOCK;
                case ENDIUM -> ModBlocks.ENDIUM_PORTAL_BLOCK;
            }).get();
            Card card = new Card();
            for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) {
                if (x > 0 && x < 4 && y > 0 && y < 4) continue;
                ItemLike part = endium && x % 4 == 0 && y % 4 == 0 ? ModBlocks.ENDIUM_PORTAL_ANGLE.get() : endium && x == 2 && y == 0 ? ModBlocks.ENDIUM_PORTAL_HEART.get() : frame;
                card.block(4 + x * 16, 5 + y * 16, part);
            }
            card.in(36, 37, ModItems.PORTAL_KEY.get());
            card.text(92, 8, 84, frame.getName()).text(92, 22, 84, GREY, endium ? "portal.parts" : "portal.blocks", 16).text(92, 36, 84, GREY, "portal.key").text(92, 50, 84, GREY, "portal.second");
            if (endium) card.text(92, 66, 84, GREEN, "portal.endless");
            else card.text(92, 66, 84, RED, "portal.range", metal.range);
            cards.add(card);
        }
        return cards;
    }

    private static Card anvil(RegistryObject<Block> anvil, int saved, int uses) {
        ItemStack worn = new ItemStack(ModItems.PALADIUM_PICKAXE.get()), mended = worn.copy();
        worn.setDamageValue(worn.getMaxDamage() * 3 / 4);
        mended.setDamageValue(worn.getMaxDamage() / 2);
        Card card = new Card().in(6, 4, worn).in(36, 4, ModItems.PALADIUM_INGOT.get()).arrow(62, 4).out(96, 4, mended).block(124, 4, anvil.get()).text(0, 28, 150, GREEN, "metal_anvil.saved", saved);
        return uses == 0 ? card.text(0, 42, 150, GREEN, "metal_anvil.unbreakable") : card.text(0, 42, 150, RED, "metal_anvil.uses", uses);
    }

    /** The pyramid seen from the front, on three of its five floors, then what finishes it and what feeds it. */
    private static Card finder() {
        Card card = new Card().block(50, 2, ModBlocks.HOME_FINDER.get());
        for (int floor = 1; floor <= 3; floor++) for (int i = -floor; i <= floor; i++) card.block(50 + i * 16, 2 + floor * 16, ModBlocks.EMPOWERED_QUARTZ.get());
        card.in(118, 2, new ItemStack(ModItems.TITANE_FASTSWORD.get())).in(118, 24, new ItemStack(ModItems.FINDIUM.get(), 16));
        return card.text(138, 7, 38, GREY, "home_finder.sword").text(138, 29, 38, GREY, "home_finder.findium").text(0, 70, 176, GREY, "home_finder.floors").text(0, 82, 176, GREEN, "home_finder.reach");
    }

    private static List<Card> furnace() {
        List<Card> cards = new ArrayList<>();
        cards.add(furnace(new ItemStack(ModItems.FURNACE_UPGRADE.get()), PalafurnaceBoosts.UPGRADE_SPEED).text(0, 46, 150, GREY, "palafurnace.upgrade"));
        for (RegistryObject<Item> coal : List.of(ModItems.GOLD_MIXED_COAL, ModItems.AMETHYST_COAL, ModItems.TITANE_COAL, ModItems.PALADIUM_COAL)) {
            ItemStack stack = new ItemStack(coal.get());
            cards.add(furnace(stack, PalafurnaceBoosts.coalBoost(stack)).text(0, 46, 150, GREY, "palafurnace.coal"));
        }
        return cards;
    }

    private static Card furnace(ItemStack stack, double speed) {
        return new Card().in(8, 10, stack).block(36, 10, ModBlocks.PALADIUM_FURNACE.get()).text(62, 14, 88, GREEN, "palafurnace.speed", String.format(Locale.ROOT, "%.1f", speed));
    }
}
