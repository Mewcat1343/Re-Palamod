package net.mew.repalamod.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Where to find what has no recipe, and how to use what does not explain itself. Text: "jei.repalamod.info.(topic)". */
final class JeiInfo {
    private JeiInfo() {}

    static void register(IRecipeRegistration registration) {
        add(registration, "seeds", ModItems.EGGPLANT_SEEDS, ModItems.CHERVIL_SEEDS, ModItems.KIWANO_SEEDS, ModItems.ORANGEBLUE_SEEDS);
        add(registration, "fruits", ModItems.EGGPLANT, ModItems.CHERVIL, ModItems.KIWANO, ModItems.ORANGEBLUE);
        add(registration, "moon_piece", ModItems.MOON_PIECE);
        add(registration, "tusk", ModItems.TUSK);
        add(registration, "wither_dust", ModItems.WITHER_DUST);
        add(registration, "corrupted_parasite", ModItems.CORRUPTED_PARASITE);
        add(registration, "corrupted_skull", ModItems.CORRUPTED_SKULL);
        add(registration, "crab_egg", ModItems.CRAB_EGG);
        add(registration, "snail_shells", ModItems.SNAIL_SHELL, ModItems.AMETHYST_SNAIL_SHELL, ModItems.TITANE_SNAIL_SHELL, ModItems.PALADIUM_SNAIL_SHELL);
        add(registration, "pets", ModItems.PET_SNACK, ModItems.SMALL_PET_XP, ModItems.MEDIUM_PET_XP, ModItems.BIG_PET_XP);
        add(registration, "endium_heart", ModItems.ENDIUM_HEART);
        add(registration, "legendary_stones", ModItems.LEGENDARY_STONE_OF_CHAOS, ModItems.LEGENDARY_STONE_OF_FORTUNE, ModItems.LEGENDARY_STONE_OF_TELEPORTATION,
                ModItems.LEGENDARY_STONE_OF_JOBS, ModItems.LEGENDARY_STONE_OF_POWER, ModItems.LEGENDARY_STONE_OF_INVISIBILITY);
        add(registration, "xp_bottles", ModItems.MINER_XP_BOTTLE, ModItems.FARMER_XP_BOTTLE, ModItems.HUNTER_XP_BOTTLE, ModItems.ALCHEMIST_XP_BOTTLE);
        add(registration, "x10_xp_potion", ModItems.X10_XP_POTION);
        add(registration, "tickets", ModItems.MARCH_TICKET, ModItems.MAY_TICKET, ModItems.SEPTEMBER_TICKET, ModItems.JUNE_TICKET, ModItems.JULY_TICKET, ModItems.AUGUST_TICKET, ModItems.EASTER_TICKET);
        add(registration, "gifts", ModItems.CANDY, ModItems.DOUBLE_ICE_CREAM, ModItems.XP_BERRY);
        add(registration, "discs", ModItems.FUZEIII_DISC, ModItems.FUZE_REINE_DES_NEIGES_DISC, ModItems.KUMIZ_DISC, ModItems.MII_CHALLENGE_DISC, ModItems.ROULETTE_PALADIUM_DISC,
                ModItems.CHRISTMAS_DISC, ModItems.PALADIUM_GO_DISC, ModItems.PALADIUM_BEST_SONG_DISC, ModItems.HALLOWEEN_DISC, ModItems.REFUZAY_DISC, ModItems.NATIONS_GLORY_DISC);
        add(registration, "vault", ModBlocks.VAULT, ModItems.AMETHYST_KEY, ModItems.TITANE_KEY, ModItems.PALADIUM_KEY, ModItems.ENDIUM_KEY);
        add(registration, "golem", ModItems.GUARDIAN_STONE, ModBlocks.GUARDIAN_BLOCK, ModBlocks.GUARDIAN_KEEPER, ModItems.GUARDIAN_WHITELIST, ModItems.GUARDIAN_RENAMER, ModItems.GUARDIAN_HAMMER, ModItems.WRENCH);
        add(registration, "guardian_box", ModBlocks.GUARDIAN_BOX_BLOCK, ModBlocks.GUARDIAN_BOX_FRAME, ModItems.MINI_GOLEM, ModBlocks.FOOD_MACHINE, ModItems.GOLEM_FOOD);
        add(registration, "golem_cosmetics", ModItems.GOLEM_SKIN_DIRTY, ModItems.GOLEM_SKIN_FUTURIST, ModItems.GOLEM_SKIN_STEAMPUNK, ModItems.GOLEM_SKIN_CHRISTMAS, ModItems.GOLEM_PARTICLES_ENDER, ModItems.GOLEM_PARTICLES_FLAME,
                ModItems.GOLEM_HAT_FARMER, ModItems.GOLEM_HAT_LEPRECHAUN);
        add(registration, "guardians", ModItems.MANELIOS_KEY, ModItems.NIMBRIA_KEY, ModItems.TALIKUS_KEY, ModItems.VITALYS_KEY);
        add(registration, "expedition", ModBlocks.EXPEDITION_GATE);
        add(registration, "elevator", ModBlocks.ELEVATOR);
        add(registration, "cauldron", ModBlocks.CAULDRON_CORE, ModBlocks.CAULDRON_CASING);
        add(registration, "flask", ModItems.FLASK_BOTTLE);
        add(registration, "extractor", ModItems.EXTRACTOR);
        add(registration, "glueballs", ModItems.GLUEBALL_PATTERN, ModItems.GREEN_GLUEBALL, ModItems.BLUE_GLUEBALL, ModItems.YELLOW_GLUEBALL, ModItems.RED_GLUEBALL, ModItems.ORANGE_GLUEBALL,
                ModItems.GRAY_GLUEBALL, ModItems.PURPLE_GLUEBALL, ModItems.GREEN_FLASH_GLUEBALL, ModItems.GREEN_DARK_GLUEBALL, ModItems.CYAN_GLUEBALL);
        add(registration, "corruption", ModItems.CORRUPTION_IMMUNITY_POTION, ModBlocks.CORRUPTED_BLOCK, ModBlocks.PURIFICATION_TABLE, ModItems.IMPERFECT_PURIFITE, ModItems.MEDIUM_PURIFITE, ModItems.AWESOME_PURIFITE, ModItems.PERFECT_PURIFITE, ModItems.DIVINE_PURIFITE);
        add(registration, "fertility_totem", ModBlocks.FERTILITY_TOTEM, ModBlocks.FERTILE_SOIL);
        add(registration, "mining_world", ModBlocks.MINING_GATE);
        add(registration, "portals", ModItems.PORTAL_KEY, ModBlocks.AMETHYST_PORTAL_BLOCK, ModBlocks.TITANE_PORTAL_BLOCK, ModBlocks.PALADIUM_PORTAL_BLOCK, ModBlocks.ENDIUM_PORTAL_BLOCK, ModBlocks.ENDIUM_PORTAL_ANGLE, ModBlocks.ENDIUM_PORTAL_HEART);
        add(registration, "home_finder", ModBlocks.HOME_FINDER, ModItems.HOUSING_STONE, ModBlocks.EMPOWERED_QUARTZ);
        add(registration, "safes", ModBlocks.SAFE, ModBlocks.MEGASAFE, ModBlocks.ULTRASAFE);
        add(registration, "runes", ModItems.COMMON_RUNE_FRAGMENT, ModItems.RARE_RUNE_FRAGMENT, ModItems.COMMON_RUNE, ModItems.RARE_RUNE, ModItems.EPIC_RUNE, ModItems.LEGENDARY_RUNE);
        add(registration, "contracts", ModItems.SCROLL);
        add(registration, "random_ore", ModBlocks.DEEPSLATE_RANDOM_ORE);
        add(registration, "unstable_ore", ModBlocks.UNSTABLE_ORE);
        add(registration, "saplings", ModBlocks.MAPLE_SAPLING, ModBlocks.JACARANDA_SAPLING, ModBlocks.JUDEECERCIS_SAPLING, ModBlocks.WATER_BIRCH_SAPLING, ModBlocks.OSTRYA_SAPLING);
        add(registration, "god_pickaxe", ModItems.GOD_PICKAXE, ModItems.GOD_SMELT_UPGRADE, ModItems.GOD_WIDE_UPGRADE);
        add(registration, "creative", ModItems.ADMIN_RADIO, ModItems.MODERATOR_STICK);
    }

    @SafeVarargs
    private static void add(IRecipeRegistration registration, String topic, Supplier<? extends ItemLike>... items) {
        List<ItemStack> stacks = Stream.of(items).map(item -> new ItemStack(item.get())).toList();
        registration.addIngredientInfo(stacks, VanillaTypes.ITEM_STACK, Component.translatable("jei.repalamod.info." + topic));
    }
}
