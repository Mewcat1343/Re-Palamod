package net.mew.repalamod.registry;

import static net.minecraft.world.item.Rarity.COMMON;
import static net.minecraft.world.item.Rarity.EPIC;
import static net.minecraft.world.item.Rarity.RARE;
import static net.minecraft.world.item.Rarity.UNCOMMON;

import java.util.EnumMap;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alchemy.ExtractorBlock;
import net.mew.repalamod.content.alchemy.Glueball;
import net.mew.repalamod.content.alchemy.GlueballItem;
import net.mew.repalamod.content.amulet.AmuletItem;
import net.mew.repalamod.content.arrow.ModArrowEntity;
import net.mew.repalamod.content.arrow.ModArrowItem;
import net.mew.repalamod.content.backpack.BackpackItem;
import net.mew.repalamod.content.boss.BossKeyItem;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.consumable.DrinkItem;
import net.mew.repalamod.content.consumable.QuestBoost;
import net.mew.repalamod.content.consumable.XpBoost;
import net.mew.repalamod.content.explosive.DynamiteItem;
import net.mew.repalamod.content.gadget.VolleyBallEntity;
import net.mew.repalamod.content.gadget.CaptureStoneItem;
import net.mew.repalamod.content.gadget.ChronometerItem;
import net.mew.repalamod.content.gadget.FieldGadgets;
import net.mew.repalamod.content.gadget.GadgetItem;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.armor.AntiqueArmorItem;
import net.mew.repalamod.content.armor.JetpackItem;
import net.mew.repalamod.content.armor.LegendaryArmorItem;
import net.mew.repalamod.content.armor.PrototypeArmorItem;
import net.mew.repalamod.content.cave.CaveArmorItem;
import net.mew.repalamod.content.cave.GeodeItem;
import net.mew.repalamod.content.compass.MetalCompassItem;
import net.mew.repalamod.content.consumable.CandyItem;
import net.mew.repalamod.content.gadget.HangGliderItem;
import net.mew.repalamod.content.portal.PortalKeyItem;
import net.mew.repalamod.content.stone.InfiniteGauntletItem;
import net.mew.repalamod.content.grapple.GrappleItem;
import net.mew.repalamod.content.legendary.ObsidianPickaxeItem;
import net.mew.repalamod.content.legendary.LuckySwordItem;
import net.mew.repalamod.content.legendary.LuckyBeansItem;
import net.mew.repalamod.content.legendary.GodUpgradeItem;
import net.mew.repalamod.content.legendary.GodPickaxeItem;
import net.mew.repalamod.content.legendary.GauntletItem;
import net.mew.repalamod.content.gadget.MagnetItem;
import net.mew.repalamod.content.gadget.SwitchableItem;
import net.mew.repalamod.content.gadget.UnclaimFinderItem;
import net.mew.repalamod.content.misc.NationsGloryDiscItem;
import net.mew.repalamod.content.modifier.ModifiableExcavatorItem;
import net.mew.repalamod.content.modifier.ModifiableHammerItem;
import net.mew.repalamod.content.corruption.Corruption;
import net.mew.repalamod.content.contract.ContractItem;
import net.mew.repalamod.content.gadget.Radios;
import net.mew.repalamod.content.golem.GolemItems;
import net.mew.repalamod.content.golem.GolemSheet;
import net.mew.repalamod.content.rune.RuneItem;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.content.mount.HornItem;
import net.mew.repalamod.content.mount.MountGemItem;
import net.mew.repalamod.content.pet.PetEggItem;
import net.mew.repalamod.content.ring.RingItem;
import net.mew.repalamod.content.ring.RingSize;
import net.mew.repalamod.content.stone.LegendaryStoneItem;
import net.mew.repalamod.content.tool.ModFishingRodItem;
import net.mew.repalamod.content.tool.PaladiumBowItem;
import net.mew.repalamod.content.tool.PowerStickItem;
import net.mew.repalamod.content.tool.RadiusHoeItem;
import net.mew.repalamod.content.tool.SeedplanterItem;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.content.treasure.Hearts;
import net.mew.repalamod.content.treasure.MagicalToolItem;
import net.mew.repalamod.content.treasure.ModeratorStickItem;
import net.mew.repalamod.content.treasure.PlayerSaddleItem;
import net.mew.repalamod.content.treasure.PollenItem;
import net.mew.repalamod.content.wand.BuilderWandItem;
import net.mew.repalamod.content.wither.WitherGemItem;
import net.mew.repalamod.content.wither.WitherKind;
import net.mew.repalamod.content.wither.WitherUpgradeItem;
import net.mew.repalamod.content.tool.ModSwordItem;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.material.RecentStats;
import net.mew.repalamod.material.ToolMaterial;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.ForgeMod;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.NameTagItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Every item that does not place a block. The items that do are registered with their block in {@link ModBlocks}.
 * Tool lines read: id, rarity, tier(durability, mining speed, attack damage bonus, enchantability), attack speed.
 */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, RepalamodMod.MODID);
    public static final Map<Glueball, RegistryObject<Item>> GLUEBALLS = new EnumMap<>(Glueball.class);

    // --- Raw ores and nuggets ------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> ENDIUM_FRAGMENT = item("endium_fragment", UNCOMMON);
    public static final RegistryObject<Item> ENDIUM_NUGGET = item("endium_nugget", RARE);
    public static final RegistryObject<Item> IRON_PARTICLES = item("iron_particles");
    public static final RegistryObject<Item> GOLD_PARTICLES = item("gold_particles");
    public static final RegistryObject<Item> DIAMOND_PARTICLES = item("diamond_particles");
    public static final RegistryObject<Item> AMETHYST_PARTICLES = item("amethyst_particles");
    public static final RegistryObject<Item> TITANE_PARTICLES = item("titane_particles");
    public static final RegistryObject<Item> PALADIUM_PARTICLES = item("paladium_particles");
    public static final RegistryObject<Item> COPPER_PARTICLES = item("copper_particles");
    public static final RegistryObject<Item> EMERALD_PARTICLES = item("emerald_particles", UNCOMMON);
    public static final RegistryObject<Item> DIAMOND_STRING = item("diamond_string", UNCOMMON);
    public static final RegistryObject<Item> RAW_AMETHYST = item("raw_amethyst");
    public static final RegistryObject<Item> RAW_TITANE = item("raw_titane");
    public static final RegistryObject<Item> RAW_PALADIUM = item("raw_paladium");
    public static final RegistryObject<Item> RAW_GREEN_PALADIUM = item("raw_green_paladium", UNCOMMON);
    public static final RegistryObject<Item> ENDIUM_PARTICLE = item("endium_particle", RARE);
    public static final RegistryObject<Item> RAW_AMETHYST_NUGGET = item("raw_amethyst_nugget");
    public static final RegistryObject<Item> RAW_TITANE_NUGGET = item("raw_titane_nugget");
    public static final RegistryObject<Item> RAW_PALADIUM_NUGGET = item("raw_paladium_nugget");
    public static final RegistryObject<Item> RAW_GREEN_PALADIUM_NUGGET = item("raw_green_paladium_nugget", UNCOMMON);
    public static final RegistryObject<Item> AMETHYST_NUGGET = item("amethyst_nugget");
    public static final RegistryObject<Item> TITANE_NUGGET = item("titane_nugget");
    public static final RegistryObject<Item> PALADIUM_NUGGET = item("paladium_nugget");
    public static final RegistryObject<Item> GREEN_PALADIUM_NUGGET = item("green_paladium_nugget", UNCOMMON);
    public static final RegistryObject<Item> RAW_INVOKER_STONE = item("raw_invoker_stone", UNCOMMON);
    public static final RegistryObject<Item> RAW_INVOKER_STONE_NUGGET = item("raw_invoker_stone_nugget", UNCOMMON);
    public static final RegistryObject<Item> INVOKER_NUGGET = item("invoker_nugget", UNCOMMON);

    // --- Ingots and gems -----------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_INGOT = item("amethyst_ingot");
    public static final RegistryObject<Item> TITANE_INGOT = item("titane_ingot");
    public static final RegistryObject<Item> PALADIUM_INGOT = item("paladium_ingot");
    public static final RegistryObject<Item> FINDIUM = item("findium", UNCOMMON);
    public static final RegistryObject<Item> TRIXIUM = item("trixium", UNCOMMON);
    public static final RegistryObject<Item> GREEN_PALADIUM_INGOT = item("green_paladium_ingot", UNCOMMON);
    public static final RegistryObject<Item> INVOKER_STONE = item("invoker_stone", UNCOMMON);
    public static final RegistryObject<Item> ENDIUM_INGOT = item("endium_ingot", EPIC);
    public static final RegistryObject<Item> SYMBIOTIUM = item("symbiotium", UNCOMMON);
    public static final RegistryObject<Item> MIXED_ENDIUM_INGOT = item("mixed_endium_ingot", RARE);

    // --- Guardian golem ------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> GUARDIAN_STONE = register("guardian_stone", () -> new GolemItems.Stone(new Item.Properties().rarity(RARE).stacksTo(1)));
    public static final RegistryObject<Item> MINI_GOLEM = register("mini_golem", () -> new GolemItems.Mini(new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> GOLEM_FOOD = item("golem_food");
    public static final RegistryObject<Item> GUARDIAN_WHITELIST = register("guardian_whitelist", () -> new GolemItems.Whitelist(new Item.Properties()));
    public static final RegistryObject<Item> GUARDIAN_RENAMER = register("guardian_renamer", () -> new GolemItems.Renamer(new Item.Properties()));
    public static final RegistryObject<Item> GUARDIAN_HAMMER = register("guardian_hammer", () -> new Item(new Item.Properties().durability(3)));
    public static final RegistryObject<Item> WRENCH = register("wrench", () -> new GolemItems.Wrench(new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> GOLEM_SKIN_DIRTY = register("golem_skin_dirty", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(UNCOMMON), GolemSheet.SKIN, "dirty"));
    public static final RegistryObject<Item> GOLEM_SKIN_FUTURIST = register("golem_skin_futurist", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(RARE), GolemSheet.SKIN, "futurist"));
    public static final RegistryObject<Item> GOLEM_SKIN_STEAMPUNK = register("golem_skin_steampunk", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(RARE), GolemSheet.SKIN, "steampunk"));
    public static final RegistryObject<Item> GOLEM_SKIN_CHRISTMAS = register("golem_skin_christmas", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(RARE), GolemSheet.SKIN, "christmas"));
    public static final RegistryObject<Item> GOLEM_PARTICLES_ENDER = register("golem_particles_ender", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(RARE), GolemSheet.PARTICLES, "ender"));
    public static final RegistryObject<Item> GOLEM_PARTICLES_FLAME = register("golem_particles_flame", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(RARE), GolemSheet.PARTICLES, "flame"));
    public static final RegistryObject<Item> GOLEM_HAT_FARMER = register("golem_hat_farmer", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(UNCOMMON), GolemSheet.HAT, "hat_farmer"));
    public static final RegistryObject<Item> GOLEM_HAT_LEPRECHAUN = register("golem_hat_leprechaun", () -> new GolemItems.Cosmetic(new Item.Properties().rarity(UNCOMMON), GolemSheet.HAT, "hat_leprechaun"));

    // --- Sticks --------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_STICK = item("amethyst_stick");
    public static final RegistryObject<Item> TITANE_STICK = item("titane_stick");
    public static final RegistryObject<Item> PALADIUM_STICK = item("paladium_stick");
    public static final RegistryObject<Item> GREEN_PALADIUM_STICK = item("green_paladium_stick", UNCOMMON);
    public static final RegistryObject<Item> ENDIUM_STICK = item("endium_stick", RARE);
    public static final RegistryObject<Item> IRON_STICK = item("iron_stick");
    public static final RegistryObject<Item> COPPER_STICK = item("copper_stick");
    public static final RegistryObject<Item> GOLDEN_STICK = item("golden_stick");

    // --- Compressed blocks and refined materials -----------------------------------------------------------------------
    public static final RegistryObject<Item> COMPRESSED_AMETHYST = item("compressed_amethyst");
    public static final RegistryObject<Item> AMETHYST_POLLEN = register("amethyst_pollen", () -> new PollenItem(new Item.Properties().rarity(COMMON), 1));
    public static final RegistryObject<Item> COMPRESSED_TITANE = item("compressed_titane");
    public static final RegistryObject<Item> TITANE_POLLEN = register("titane_pollen", () -> new PollenItem(new Item.Properties().rarity(COMMON), 2));
    public static final RegistryObject<Item> COMPRESSED_PALADIUM = item("compressed_paladium", UNCOMMON);
    public static final RegistryObject<Item> PALADIUM_POLLEN = register("paladium_pollen", () -> new PollenItem(new Item.Properties().rarity(COMMON), 3));
    public static final RegistryObject<Item> COMPRESSED_GREEN_PALADIUM = item("compressed_green_paladium", RARE);
    public static final RegistryObject<Item> COMPRESSED_ENDIUM = item("compressed_endium", RARE);
    public static final RegistryObject<Item> ENDIUM_HEART = gadget("endium_heart", EPIC, 16, 20, true, Hearts::eat);
    public static final RegistryObject<Item> PALADIUM_HEART = item("paladium_heart", UNCOMMON);
    public static final RegistryObject<Item> ENDIUM_POLLEN = register("endium_pollen", () -> new PollenItem(new Item.Properties().rarity(RARE), 4));
    public static final RegistryObject<Item> IMPERFECT_PURIFITE = gadget("imperfect_purifite", COMMON, 64, 20, true, FieldGadgets.purify(1, false));
    public static final RegistryObject<Item> MEDIUM_PURIFITE = gadget("medium_purifite", COMMON, 64, 20, true, FieldGadgets.purify(2, false));
    public static final RegistryObject<Item> AWESOME_PURIFITE = gadget("awesome_purifite", UNCOMMON, 64, 20, true, FieldGadgets.purify(3, false));
    public static final RegistryObject<Item> PERFECT_PURIFITE = gadget("perfect_purifite", UNCOMMON, 64, 20, true, FieldGadgets.purify(99, false));
    public static final RegistryObject<Item> DIVINE_PURIFITE = gadget("divine_purifite", RARE, 64, 20, true, FieldGadgets.purify(99, true));
    public static final RegistryObject<Item> CORRUPTED_POWDER = item("corrupted_powder", RARE);
    public static final RegistryObject<Item> CORRUPTED_STEEL_PLATE = item("corrupted_steel_plate", UNCOMMON);

    // --- Coal ----------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_COAL = item("amethyst_coal");
    public static final RegistryObject<Item> TITANE_COAL = item("titane_coal");
    public static final RegistryObject<Item> GOLD_MIXED_COAL = item("gold_mixed_coal");
    public static final RegistryObject<Item> PALADIUM_COAL = item("paladium_coal");

    // --- Swords --------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_SWORD = sword("amethyst_sword", COMMON, ToolMaterial.AMETHYST.tier(1999, 4.5F, 3.2F, 12), -2.2F);
    public static final RegistryObject<Item> AMETHYST_BROADSWORD = sword("amethyst_broadsword", COMMON, ToolMaterial.AMETHYST.tier(1999, 8.5F, 4.9F, 11), -3.2F);
    public static final RegistryObject<Item> AMETHYST_FASTSWORD = sword("amethyst_fastsword", COMMON, ToolMaterial.AMETHYST.tier(400, 12, 2, 18), -2.2F);
    public static final RegistryObject<Item> TITANE_SWORD = sword("titane_sword", COMMON, ToolMaterial.TITANE.tier(2999, 8.5F, 3.9F, 3), -2.4F);
    public static final RegistryObject<Item> TITANE_BROADSWORD = sword("titane_broadsword", COMMON, ToolMaterial.TITANE.tier(3299, 10.5F, 5.1F, 1), -3.1F);
    public static final RegistryObject<Item> TITANE_FASTSWORD = sword("titane_fastsword", COMMON, ToolMaterial.TITANE.tier(37, 9, -0.3F, 2), -2.1F);
    public static final RegistryObject<Item> PALADIUM_SWORD = sword("paladium_sword", COMMON, ToolMaterial.PALADIUM.tier(4999, 13, 4.7F, 8), -2.4F);
    public static final RegistryObject<Item> PALADIUM_BROADSWORD = sword("paladium_broadsword", COMMON, ToolMaterial.PALADIUM.tier(5599, 5.5F, 7.7F, 4), -3.3F);
    public static final RegistryObject<Item> PALADIUM_FASTSWORD = sword("paladium_fastsword", COMMON, ToolMaterial.PALADIUM.tier(57, 6.5F, 0.7F, 8), -1.9F);
    public static final RegistryObject<Item> GREEN_PALADIUM_SWORD = sword("green_paladium_sword", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 14, 5, 11), -2.4F);
    public static final RegistryObject<Item> GREEN_PALADIUM_BROADSWORD = sword("green_paladium_broadsword", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(5599, 3.5F, 7.6F, 5), -3.2F);
    public static final RegistryObject<Item> GREEN_PALADIUM_FASTSWORD = sword("green_paladium_fastsword", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(68, 6.5F, 0.9F, 11), -1.8F);
    public static final RegistryObject<Item> ENDIUM_SWORD = sword("endium_sword", EPIC, ToolMaterial.ENDIUM.tier(5999, 17.5F, 6.1F, 11), -2.2F);
    public static final RegistryObject<Item> CORRUPTED_SWORD = sword("corrupted_sword", RARE, ToolMaterial.CORRUPTED_STEEL.tier(580, 13, 4.8F, 8), -2.3F);
    public static final RegistryObject<Item> CAPTURE_SWORD = sword("capture_sword", UNCOMMON, ToolMaterial.FINDIUM.tier(2999, 7.5F, 2.8F, 6), -2.4F);

    // --- Tools ---------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_PICKAXE = pickaxe("amethyst_pickaxe", COMMON, ToolMaterial.AMETHYST.tier(1999, 8.5F, -0.1F, 9), -3);
    public static final RegistryObject<Item> AMETHYST_AXE = axe("amethyst_axe", COMMON, ToolMaterial.AMETHYST.tier(1999, 8.5F, 7.2F, 9), -3.1F);
    public static final RegistryObject<Item> AMETHYST_SHOVEL = shovel("amethyst_shovel", COMMON, ToolMaterial.AMETHYST.tier(1999, 9, 3.3F, 12), -3);
    public static final RegistryObject<Item> AMETHYST_RADIUS_HOE = radiusHoe("amethyst_radius_hoe", COMMON, ToolMaterial.AMETHYST.tier(1999, 8.5F, 1.3F, 9), 3);
    public static final RegistryObject<Item> AMETHYST_HAMMER = hammer("amethyst_hammer", COMMON, ToolMaterial.AMETHYST.tier(1999, 10.5F, 3, 1), -3);
    public static final RegistryObject<Item> AMETHYST_EXCAVATOR = excavator("amethyst_excavator", COMMON, ToolMaterial.AMETHYST.tier(1999, 10.5F, 1, 1), -3);
    public static final RegistryObject<Item> TITANE_PICKAXE = pickaxe("titane_pickaxe", COMMON, ToolMaterial.TITANE.tier(2999, 9.5F, 1, 4), -3);
    public static final RegistryObject<Item> TITANE_AXE = axe("titane_axe", COMMON, ToolMaterial.TITANE.tier(2999, 10, 6.8F, 4), -3.1F);
    public static final RegistryObject<Item> TITANE_SHOVEL = shovel("titane_shovel", COMMON, ToolMaterial.TITANE.tier(2999, 9.5F, 2.2F, 5), -3);
    public static final RegistryObject<Item> TITANE_RADIUS_HOE = radiusHoe("titane_radius_hoe", COMMON, ToolMaterial.TITANE.tier(2999, 9.5F, 1.5F, 3), 5);
    public static final RegistryObject<Item> TITANE_HAMMER = hammer("titane_hammer", COMMON, ToolMaterial.TITANE.tier(2999, 6, 1.7F, 6), -3.1F);
    public static final RegistryObject<Item> TITANE_EXCAVATOR = excavator("titane_excavator", COMMON, ToolMaterial.TITANE.tier(2999, 10.5F, 1.7F, 4), -3.1F);
    public static final RegistryObject<Item> PALADIUM_PICKAXE = pickaxe("paladium_pickaxe", COMMON, ToolMaterial.PALADIUM.tier(4999, 13.5F, 2.7F, 7), -3);
    public static final RegistryObject<Item> PALADIUM_AXE = axe("paladium_axe", COMMON, ToolMaterial.PALADIUM.tier(4999, 13, 9.1F, 7), -3.2F);
    public static final RegistryObject<Item> PALADIUM_SHOVEL = shovel("paladium_shovel", COMMON, ToolMaterial.PALADIUM.tier(4999, 10.5F, 2.7F, 7), -3);
    public static final RegistryObject<Item> PALADIUM_RADIUS_HOE = radiusHoe("paladium_radius_hoe", UNCOMMON, ToolMaterial.PALADIUM.tier(4999, 6, 2.7F, 8), 7);
    public static final RegistryObject<Item> PALADIUM_HAMMER = hammer("paladium_hammer", COMMON, ToolMaterial.PALADIUM.tier(4999, 6, 1.7F, 6), -3.1F);
    public static final RegistryObject<Item> PALADIUM_EXCAVATOR = excavator("paladium_excavator", COMMON, ToolMaterial.PALADIUM.tier(4999, 6, 2.3F, 6), -3.1F);
    public static final RegistryObject<Item> GREEN_PALADIUM_PICKAXE = pickaxe("green_paladium_pickaxe", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 14, 2.6F, 8), -3);
    public static final RegistryObject<Item> GREEN_PALADIUM_AXE = axe("green_paladium_axe", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 13.5F, 9.4F, 8), -3.2F);
    public static final RegistryObject<Item> GREEN_PALADIUM_SHOVEL = shovel("green_paladium_shovel", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 11, 3.7F, 8), -3);
    public static final RegistryObject<Item> GREEN_PALADIUM_RADIUS_HOE = radiusHoe("green_paladium_radius_hoe", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 6.5F, 3.3F, 8), 9);
    public static final RegistryObject<Item> GREEN_PALADIUM_HAMMER = hammer("green_paladium_hammer", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 4, 2, 2), -3);
    public static final RegistryObject<Item> GREEN_PALADIUM_EXCAVATOR = excavator("green_paladium_excavator", UNCOMMON, ToolMaterial.GREEN_PALADIUM.tier(4999, 4, 2, 2), -3);
    public static final RegistryObject<Item> ENDIUM_PICKAXE = pickaxe("endium_pickaxe", EPIC, ToolMaterial.ENDIUM.tier(5999, 15.5F, 2.7F, 13), -2.9F);
    public static final RegistryObject<Item> ENDIUM_AXE = axe("endium_axe", EPIC, ToolMaterial.ENDIUM.tier(5999, 14.5F, 9.8F, 17), -3.1F);
    public static final RegistryObject<Item> ENDIUM_SHOVEL = shovel("endium_shovel", EPIC, ToolMaterial.ENDIUM.tier(5999, 12.5F, 3.9F, 15), -2.9F);
    public static final RegistryObject<Item> ENDIUM_RADIUS_HOE = radiusHoe("endium_radius_hoe", EPIC, ToolMaterial.ENDIUM.tier(5999, 8, 3.6F, 14), 11);
    public static final RegistryObject<Item> PALADIUM_BOW = register("paladium_bow", PaladiumBowItem::new);
    public static final RegistryObject<Item> PALADIUM_FISHING_ROD = fishingRod("paladium_fishing_rod", UNCOMMON, 32, 7, () -> PALADIUM_INGOT.get());
    public static final RegistryObject<Item> ENDIUM_FISHING_ROD = fishingRod("endium_fishing_rod", EPIC, 5, 8, () -> ENDIUM_NUGGET.get());

    // --- Armour --------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_ARMOR_HELMET = armor("amethyst_armor_helmet", COMMON, ModArmorMaterial.AMETHYST, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> AMETHYST_ARMOR_CHESTPLATE = armor("amethyst_armor_chestplate", COMMON, ModArmorMaterial.AMETHYST, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> AMETHYST_ARMOR_LEGGINGS = armor("amethyst_armor_leggings", COMMON, ModArmorMaterial.AMETHYST, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> AMETHYST_ARMOR_BOOTS = armor("amethyst_armor_boots", COMMON, ModArmorMaterial.AMETHYST, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> TITANE_ARMOR_HELMET = armor("titane_armor_helmet", COMMON, ModArmorMaterial.TITANE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> TITANE_ARMOR_CHESTPLATE = armor("titane_armor_chestplate", COMMON, ModArmorMaterial.TITANE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> TITANE_ARMOR_LEGGINGS = armor("titane_armor_leggings", COMMON, ModArmorMaterial.TITANE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> TITANE_ARMOR_BOOTS = armor("titane_armor_boots", COMMON, ModArmorMaterial.TITANE, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> PALADIUM_HELMET = armor("paladium_helmet", UNCOMMON, ModArmorMaterial.PALADIUM, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> PALADIUM_CHESTPLATE = armor("paladium_chestplate", UNCOMMON, ModArmorMaterial.PALADIUM, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> PALADIUM_LEGGINGS = armor("paladium_leggings", UNCOMMON, ModArmorMaterial.PALADIUM, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> PALADIUM_BOOTS = armor("paladium_boots", UNCOMMON, ModArmorMaterial.PALADIUM, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> GREEN_PALADIUM_HELMET = armor("green_paladium_helmet", UNCOMMON, ModArmorMaterial.GREEN_PALADIUM, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> GREEN_PALADIUM_CHESTPLATE = armor("green_paladium_chestplate", UNCOMMON, ModArmorMaterial.GREEN_PALADIUM, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> GREEN_PALADIUM_LEGGINGS = armor("green_paladium_leggings", UNCOMMON, ModArmorMaterial.GREEN_PALADIUM, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> GREEN_PALADIUM_BOOTS = armor("green_paladium_boots", UNCOMMON, ModArmorMaterial.GREEN_PALADIUM, ArmorItem.Type.BOOTS);
    // Paladium Bedrock only
    public static final RegistryObject<Item> PROTO_PALADIUM_HELMET = prototype("proto_paladium_helmet", UNCOMMON, ModArmorMaterial.PROTO_PALADIUM, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> PROTO_PALADIUM_CHESTPLATE = prototype("proto_paladium_chestplate", UNCOMMON, ModArmorMaterial.PROTO_PALADIUM, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> PROTO_PALADIUM_LEGGINGS = prototype("proto_paladium_leggings", UNCOMMON, ModArmorMaterial.PROTO_PALADIUM, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> PROTO_PALADIUM_BOOTS = prototype("proto_paladium_boots", UNCOMMON, ModArmorMaterial.PROTO_PALADIUM, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> PROTO_GREEN_PALADIUM_HELMET = prototype("proto_green_paladium_helmet", RARE, ModArmorMaterial.PROTO_GREEN_PALADIUM, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> PROTO_GREEN_PALADIUM_CHESTPLATE = prototype("proto_green_paladium_chestplate", RARE, ModArmorMaterial.PROTO_GREEN_PALADIUM, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> PROTO_GREEN_PALADIUM_LEGGINGS = prototype("proto_green_paladium_leggings", RARE, ModArmorMaterial.PROTO_GREEN_PALADIUM, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> PROTO_GREEN_PALADIUM_BOOTS = prototype("proto_green_paladium_boots", RARE, ModArmorMaterial.PROTO_GREEN_PALADIUM, ArmorItem.Type.BOOTS);
    public static final List<RegistryObject<Item>> PROTOTYPE_ARMOR = List.of(PROTO_PALADIUM_HELMET, PROTO_PALADIUM_CHESTPLATE, PROTO_PALADIUM_LEGGINGS, PROTO_PALADIUM_BOOTS,
            PROTO_GREEN_PALADIUM_HELMET, PROTO_GREEN_PALADIUM_CHESTPLATE, PROTO_GREEN_PALADIUM_LEGGINGS, PROTO_GREEN_PALADIUM_BOOTS);

    public static final RegistryObject<Item> ENDIUM_HELMET = armor("endium_helmet", EPIC, ModArmorMaterial.ENDIUM, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ENDIUM_CHESTPLATE = armor("endium_chestplate", EPIC, ModArmorMaterial.ENDIUM, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ENDIUM_LEGGINGS = armor("endium_leggings", EPIC, ModArmorMaterial.ENDIUM, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ENDIUM_BOOTS = armor("endium_boots", EPIC, ModArmorMaterial.ENDIUM, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> SYMBIOTIC_ARMOR_HELMET = armor("symbiotic_armor_helmet", RARE, ModArmorMaterial.SYMBIOTIC, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> SYMBIOTIC_ARMOR_CHESTPLATE = armor("symbiotic_armor_chestplate", RARE, ModArmorMaterial.SYMBIOTIC, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> SYMBIOTIC_ARMOR_LEGGINGS = armor("symbiotic_armor_leggings", RARE, ModArmorMaterial.SYMBIOTIC, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> SYMBIOTIC_ARMOR_BOOTS = armor("symbiotic_armor_boots", RARE, ModArmorMaterial.SYMBIOTIC, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> HOOD_HELMET = armor("hood_helmet", UNCOMMON, ModArmorMaterial.HOOD, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> INVOKER_HELMET = armor("invoker_helmet", RARE, ModArmorMaterial.INVOKER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> INVOKER_CHESTPLATE = armor("invoker_chestplate", RARE, ModArmorMaterial.INVOKER, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> INVOKER_LEGGINGS = armor("invoker_leggings", RARE, ModArmorMaterial.INVOKER, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> INVOKER_BOOTS = armor("invoker_boots", RARE, ModArmorMaterial.INVOKER, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> MIXED_ENDIUM_HELMET = armor("mixed_endium_helmet", EPIC, ModArmorMaterial.MIXED_ENDIUM, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> MIXED_ENDIUM_CHESTPLATE = armor("mixed_endium_chestplate", EPIC, ModArmorMaterial.MIXED_ENDIUM, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> MIXED_ENDIUM_LEGGINGS = armor("mixed_endium_leggings", EPIC, ModArmorMaterial.MIXED_ENDIUM, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> MIXED_ENDIUM_BOOTS = armor("mixed_endium_boots", EPIC, ModArmorMaterial.MIXED_ENDIUM, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> CHRISTMAS_HELMET = armor("christmas_helmet", UNCOMMON, ModArmorMaterial.CHRISTMAS, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> CHRISTMAS_CHESTPLATE = armor("christmas_chestplate", UNCOMMON, ModArmorMaterial.CHRISTMAS, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> CHRISTMAS_LEGGINGS = armor("christmas_leggings", UNCOMMON, ModArmorMaterial.CHRISTMAS, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> CHRISTMAS_BOOTS = armor("christmas_boots", UNCOMMON, ModArmorMaterial.CHRISTMAS, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> TOURNAMENT_BLUE_HELMET = armor("tournament_blue_helmet", UNCOMMON, ModArmorMaterial.TOURNAMENT_BLUE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> TOURNAMENT_BLUE_CHESTPLATE = armor("tournament_blue_chestplate", UNCOMMON, ModArmorMaterial.TOURNAMENT_BLUE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> TOURNAMENT_BLUE_LEGGINGS = armor("tournament_blue_leggings", UNCOMMON, ModArmorMaterial.TOURNAMENT_BLUE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> TOURNAMENT_BLUE_BOOTS = armor("tournament_blue_boots", UNCOMMON, ModArmorMaterial.TOURNAMENT_BLUE, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> TOURNAMENT_RED_HELMET = armor("tournament_red_helmet", UNCOMMON, ModArmorMaterial.TOURNAMENT_RED, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> TOURNAMENT_RED_CHESTPLATE = armor("tournament_red_chestplate", UNCOMMON, ModArmorMaterial.TOURNAMENT_RED, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> TOURNAMENT_RED_LEGGINGS = armor("tournament_red_leggings", UNCOMMON, ModArmorMaterial.TOURNAMENT_RED, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> TOURNAMENT_RED_BOOTS = armor("tournament_red_boots", UNCOMMON, ModArmorMaterial.TOURNAMENT_RED, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> SCUBA_HELMET = legendary("scuba_helmet", ArmorItem.Type.HELMET, 700, "scuba");
    public static final RegistryObject<Item> SLIMY_HELMET = legendary("slimy_helmet", ArmorItem.Type.HELMET, 500, "slimy");
    public static final RegistryObject<Item> CAVE_HELMET = legendary("cave_helmet", ArmorItem.Type.HELMET, 700, "cave_helmet");
    public static final RegistryObject<Item> JUMP_CHEST = legendary("jump_chest", ArmorItem.Type.CHESTPLATE, 700, "jump_chest");
    public static final RegistryObject<Item> ANTIQUE_HELMET = register("antique_helmet", () -> new AntiqueArmorItem(ArmorItem.Type.HELMET, new Item.Properties().rarity(EPIC)));
    public static final RegistryObject<Item> ANTIQUE_CHESTPLATE = register("antique_chestplate", () -> new AntiqueArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(EPIC)));
    public static final RegistryObject<Item> ANTIQUE_LEGGINGS = register("antique_leggings", () -> new AntiqueArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(EPIC)));
    public static final RegistryObject<Item> ANTIQUE_BOOTS = register("antique_boots", () -> new AntiqueArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().rarity(EPIC)));
    public static final RegistryObject<Item> JETPACK = register("jetpack", () -> new JetpackItem(ModArmorMaterial.LEGENDARY, new Item.Properties().rarity(EPIC)));
    public static final RegistryObject<Item> TRAVEL_LEGGINGS = legendary("travel_leggings", ArmorItem.Type.LEGGINGS, 700, "travel_leggings",
            new LegendaryArmorItem.Bonus(() -> Attributes.MOVEMENT_SPEED, 0.15D, AttributeModifier.Operation.MULTIPLY_BASE));
    public static final RegistryObject<Item> TRAVEL_BOOTS = legendary("travel_boots", ArmorItem.Type.BOOTS, 700, "travel_boots",
            new LegendaryArmorItem.Bonus(ForgeMod.STEP_HEIGHT_ADDITION, 0.6D, AttributeModifier.Operation.ADDITION));
    public static final RegistryObject<Item> ROLLER_SKATES = legendary("roller_skates", ArmorItem.Type.BOOTS, 600, "roller");
    public static final RegistryObject<Item> WEIGHTED_BOOTS = legendary("weighted_boots", ArmorItem.Type.BOOTS, 900, "weighted_boots",
            new LegendaryArmorItem.Bonus(() -> Attributes.KNOCKBACK_RESISTANCE, 0.8D, AttributeModifier.Operation.ADDITION),
            new LegendaryArmorItem.Bonus(() -> Attributes.MOVEMENT_SPEED, -0.1D, AttributeModifier.Operation.MULTIPLY_BASE));
    public static final RegistryObject<Item> TOURNAMENT_BLUE_SWORD = sword("tournament_blue_sword", UNCOMMON, ToolMaterial.AMETHYST.tier(1000, 6, 3.5F, 10), -2.4F);
    public static final RegistryObject<Item> TOURNAMENT_RED_SWORD = sword("tournament_red_sword", UNCOMMON, ToolMaterial.AMETHYST.tier(1000, 6, 3.5F, 10), -2.4F);

    public static final RegistryObject<Item> AMETHYST_COMPASS = compass("amethyst_compass", COMMON, MetalCompassItem.Quest.HOME);
    public static final RegistryObject<Item> TITANE_COMPASS = compass("titane_compass", COMMON, MetalCompassItem.Quest.DEATH);
    public static final RegistryObject<Item> PALADIUM_COMPASS = compass("paladium_compass", UNCOMMON, MetalCompassItem.Quest.DUNGEON);
    public static final RegistryObject<Item> ENDIUM_COMPASS = compass("endium_compass", RARE, MetalCompassItem.Quest.PREY);
    public static final RegistryObject<Item> PORTAL_KEY = register("portal_key", () -> new PortalKeyItem(new Item.Properties().stacksTo(1).rarity(UNCOMMON)));

    // --- Legendary tools -----------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> GOD_PICKAXE = register("god_pickaxe", () -> new GodPickaxeItem(new Item.Properties().stacksTo(1).rarity(EPIC).fireResistant()));
    public static final RegistryObject<Item> GOD_SMELT_UPGRADE = register("god_smelt_upgrade", () -> new GodUpgradeItem(new Item.Properties().stacksTo(16).rarity(RARE), GodPickaxeItem.Upgrade.SMELT));
    public static final RegistryObject<Item> GOD_WIDE_UPGRADE = register("god_wide_upgrade", () -> new GodUpgradeItem(new Item.Properties().stacksTo(16).rarity(EPIC), GodPickaxeItem.Upgrade.WIDE));
    public static final RegistryObject<Item> OBSIDIAN_PICKAXE = register("obsidian_pickaxe", () -> new ObsidianPickaxeItem(new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> LUCKY_SWORD = register("lucky_sword", () -> new LuckySwordItem(ToolMaterial.PALADIUM.tier(3500, 8, 4.0F, 14), -2.4F, new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> ENDIUM_GAUNTLET = register("endium_gauntlet", () -> new GauntletItem(new Item.Properties().durability(2500).rarity(EPIC).fireResistant(), 9.0D));
    public static final RegistryObject<Item> INFINITE_GAUNTLET = register("infinite_gauntlet", () -> new InfiniteGauntletItem(new Item.Properties().durability(6000).rarity(EPIC).fireResistant(), 11.0D));
    public static final RegistryObject<Item> GRAPPLE = register("grapple", () -> new GrappleItem(new Item.Properties().durability(300).rarity(UNCOMMON), false));
    public static final RegistryObject<Item> SPIDER_GLOVE = register("spider_glove", () -> new GrappleItem(new Item.Properties().durability(600).rarity(RARE), true));
    public static final RegistryObject<Item> GOLEM_SPAWNER = gadget("golem_spawner", RARE, 16, 40, true, FieldGadgets::raiseGolem);
    public static final RegistryObject<Item> WITHER_SKULL_FRAGMENT = item("wither_skull_fragment", UNCOMMON);
    public static final RegistryObject<Item> SPACE_BURGER = register("space_burger", () -> new Item(new Item.Properties().rarity(UNCOMMON).food(new FoodProperties.Builder().nutrition(14).saturationMod(0.9F)
            .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 600), 1.0F).effect(() -> new MobEffectInstance(MobEffects.JUMP, 600, 2), 1.0F).alwaysEat().build())));
    public static final RegistryObject<Item> LUCKY_BEANS = register("lucky_beans", () -> new LuckyBeansItem(new Item.Properties().rarity(UNCOMMON).food(new FoodProperties.Builder().nutrition(2).saturationMod(0.3F).alwaysEat().fast().build())));

    // --- Heads, patterns and modifiers ---------------------------------------------------------------------------------
    public static final RegistryObject<Item> SOCKET = item("socket");
    public static final RegistryObject<Item> INGOT_PATTERN = item("ingot_pattern");
    public static final RegistryObject<Item> BLOCK_PATTERN = item("block_pattern");
    public static final RegistryObject<Item> SWORD_PATTERN = item("sword_pattern");
    public static final RegistryObject<Item> BROADSWORD_PATTERN = item("broadsword_pattern");
    public static final RegistryObject<Item> FASTSWORD_PATTERN = item("fastsword_pattern");
    public static final RegistryObject<Item> PICKAXE_PATTERN = item("pickaxe_pattern");
    public static final RegistryObject<Item> AXE_PATTERN = item("axe_pattern");
    public static final RegistryObject<Item> SHOVEL_PATTERN = item("shovel_pattern");
    public static final RegistryObject<Item> RADIUS_HOE_PATTERN = item("radius_hoe_pattern");
    public static final RegistryObject<Item> HAMMER_PATTERN = item("hammer_pattern");
    public static final RegistryObject<Item> EXCAVATOR_PATTERN = item("excavator_pattern");
    public static final RegistryObject<Item> FURNACE_UPGRADE = item("furnace_upgrade", COMMON, 16);
    public static final RegistryObject<Item> AUTO_REPAIR_MODIFIER = item("auto_repair_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> FLAME_MODIFIER = item("flame_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> SMELT_MODIFIER = item("smelt_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> KNOCKBACK_MODIFIER = item("knockback_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> SPEED_MODIFIER = item("speed_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> FORTUNE_MODIFIER = item("fortune_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> DAMAGE_MODIFIER = item("damage_modifier", UNCOMMON, 16);
    public static final RegistryObject<Item> MORE_UPGRADE_MODIFIER = item("more_upgrade_modifier", RARE, 16);
    public static final RegistryObject<Item> AMETHYST_SWORD_HEAD = item("amethyst_sword_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_BROADSWORD_HEAD = item("amethyst_broadsword_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_FASTSWORD_HEAD = item("amethyst_fastsword_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_PICKAXE_HEAD = item("amethyst_pickaxe_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_AXE_HEAD = item("amethyst_axe_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_SHOVEL_HEAD = item("amethyst_shovel_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_HOE_HEAD = item("amethyst_hoe_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_HAMMER_HEAD = item("amethyst_hammer_head", COMMON, 1);
    public static final RegistryObject<Item> AMETHYST_EXCAVATOR_HEAD = item("amethyst_excavator_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_SWORD_HEAD = item("titane_sword_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_BROADSWORD_HEAD = item("titane_broadsword_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_FASTSWORD_HEAD = item("titane_fastsword_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_PICKAXE_HEAD = item("titane_pickaxe_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_AXE_HEAD = item("titane_axe_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_SHOVEL_HEAD = item("titane_shovel_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_HOE_HEAD = item("titane_hoe_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_HAMMER_HEAD = item("titane_hammer_head", COMMON, 1);
    public static final RegistryObject<Item> TITANE_EXCAVATOR_HEAD = item("titane_excavator_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_EXCAVATOR_HEAD = item("paladium_excavator_head", COMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_EXCAVATOR_HEAD = item("green_paladium_excavator_head", UNCOMMON, 1);
    public static final RegistryObject<Item> PALADIUM_SWORD_HEAD = item("paladium_sword_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_BROADSWORD_HEAD = item("paladium_broadsword_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_FASTSWORD_HEAD = item("paladium_fastsword_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_PICKAXE_HEAD = item("paladium_pickaxe_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_AXE_HEAD = item("paladium_axe_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_SHOVEL_HEAD = item("paladium_shovel_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_HOE_HEAD = item("paladium_hoe_head", COMMON, 1);
    public static final RegistryObject<Item> PALADIUM_HAMMER_HEAD = item("paladium_hammer_head", COMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_SWORD_HEAD = item("green_paladium_sword_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_BROADSWORD_HEAD = item("green_paladium_broadsword_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_FASTSWORD_HEAD = item("green_paladium_fastsword_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_PICKAXE_HEAD = item("green_paladium_pickaxe_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_AXE_HEAD = item("green_paladium_axe_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_SHOVEL_HEAD = item("green_paladium_shovel_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_HOE_HEAD = item("green_paladium_hoe_head", UNCOMMON, 1);
    public static final RegistryObject<Item> GREEN_PALADIUM_HAMMER_HEAD = item("green_paladium_hammer_head", UNCOMMON, 1);

    // --- Rings ---------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_SMALL_RING = ring("amethyst_small_ring", COMMON, RingSize.SMALL);
    public static final RegistryObject<Item> AMETHYST_MEDIUM_RING = ring("amethyst_medium_ring", COMMON, RingSize.MEDIUM);
    public static final RegistryObject<Item> AMETHYST_BIG_RING = ring("amethyst_big_ring", COMMON, RingSize.BIG);
    public static final RegistryObject<Item> TITANE_SMALL_RING = ring("titane_small_ring", COMMON, RingSize.SMALL);
    public static final RegistryObject<Item> TITANE_MEDIUM_RING = ring("titane_medium_ring", COMMON, RingSize.MEDIUM);
    public static final RegistryObject<Item> TITANE_BIG_RING = ring("titane_big_ring", COMMON, RingSize.BIG);
    public static final RegistryObject<Item> PALADIUM_SMALL_RING = ring("paladium_small_ring", UNCOMMON, RingSize.SMALL);
    public static final RegistryObject<Item> PALADIUM_MEDIUM_RING = ring("paladium_medium_ring", UNCOMMON, RingSize.MEDIUM);
    public static final RegistryObject<Item> PALADIUM_BIG_RING = ring("paladium_big_ring", UNCOMMON, RingSize.BIG);
    public static final RegistryObject<Item> GREEN_PALADIUM_SMALL_RING = ring("green_paladium_small_ring", UNCOMMON, RingSize.SMALL);
    public static final RegistryObject<Item> GREEN_PALADIUM_MEDIUM_RING = ring("green_paladium_medium_ring", UNCOMMON, RingSize.MEDIUM);
    public static final RegistryObject<Item> GREEN_PALADIUM_BIG_RING = ring("green_paladium_big_ring", UNCOMMON, RingSize.BIG);
    public static final RegistryObject<Item> ENDIUM_SMALL_RING = ring("endium_small_ring", RARE, RingSize.SMALL);
    public static final RegistryObject<Item> ENDIUM_MEDIUM_RING = ring("endium_medium_ring", RARE, RingSize.MEDIUM);
    public static final RegistryObject<Item> ENDIUM_BIG_RING = ring("endium_big_ring", RARE, RingSize.BIG);

    // --- Backpacks -----------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> LEATHER_BACKPACK = backpack("leather_backpack", COMMON, 9, 0, 0);
    public static final RegistryObject<Item> AMETHYST_BACKPACK = backpack("amethyst_backpack", COMMON, 9, 0, 0xE68FE6);
    public static final RegistryObject<Item> TITANE_BACKPACK = backpack("titane_backpack", COMMON, 27, 1, 0x9AA0AA);
    public static final RegistryObject<Item> PALADIUM_BACKPACK = backpack("paladium_backpack", UNCOMMON, 54, 1, 0xFF8A1F);
    public static final RegistryObject<Item> GREEN_PALADIUM_BACKPACK = backpack("green_paladium_backpack", UNCOMMON, 72, 2, 0x37D45A);
    public static final RegistryObject<Item> ENDIUM_BACKPACK = backpack("endium_backpack", RARE, 81, 2, 0x7A5CFF);
    /** The loot of the dungeons only goes in these; the two last ones are found there. */
    public static final RegistryObject<Item> DUNGEON_LEATHER_BACKPACK = backpack("dungeon_leather_backpack", UNCOMMON, 27, 0, 0xA5622E);
    public static final RegistryObject<Item> DUNGEON_ROBUST_BACKPACK = backpack("dungeon_robust_backpack", RARE, 54, 0, 0x5E7FA8);
    public static final RegistryObject<Item> DUNGEON_EXPERT_BACKPACK = backpack("dungeon_expert_backpack", EPIC, 81, 0, 0x8A4FC4);

    // --- Builder wands -------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_BUILDER_WAND = wand("amethyst_builder_wand", COMMON, 6, 0xE68FE6);
    public static final RegistryObject<Item> TITANE_BUILDER_WAND = wand("titane_builder_wand", COMMON, 8, 0x9AA0AA);
    public static final RegistryObject<Item> PALADIUM_BUILDER_WAND = wand("paladium_builder_wand", UNCOMMON, 10, 0xFF8A1F);
    public static final RegistryObject<Item> GREEN_PALADIUM_BUILDER_WAND = wand("green_paladium_builder_wand", UNCOMMON, 15, 0x37D45A);
    public static final RegistryObject<Item> ENDIUM_BUILDER_WAND = wand("endium_builder_wand", RARE, 20, 0x7A5CFF);

    // --- Explosives ----------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> DYNAMITE = dynamite("dynamite", COMMON, 2, 0);
    public static final RegistryObject<Item> BIG_DYNAMITE = dynamite("big_dynamite", UNCOMMON, 4, 1.5);
    public static final RegistryObject<Item> ENDIUM_DYNAMITE = dynamite("endium_dynamite", RARE, 15, 0);
    public static final RegistryObject<Item> NINJA_DYNAMITE = dynamite("ninja_dynamite", UNCOMMON, 2, 0);
    public static final RegistryObject<Item> AMETHYST_DYNAMITE = dynamite("amethyst_dynamite", COMMON, 2.5F, 0);
    public static final RegistryObject<Item> TITANE_DYNAMITE = dynamite("titane_dynamite", COMMON, 3, 0);
    public static final RegistryObject<Item> PALADIUM_DYNAMITE = dynamite("paladium_dynamite", UNCOMMON, 3.5F, 0.5);

    // --- Orbs, sticks with a power and amulets -------------------------------------------------------------------------
    public static final RegistryObject<Item> MODERATOR_STICK = register("moderator_stick", () -> new ModeratorStickItem(new Item.Properties().rarity(EPIC).stacksTo(1)));
    public static final RegistryObject<Item> JUMP_STICK = powerStick("jump_stick", UNCOMMON, 15, PowerStickItem.Power.JUMP);
    public static final RegistryObject<Item> TELEPORTATION_STICK = powerStick("teleportation_stick", UNCOMMON, 64, PowerStickItem.Power.TELEPORTATION);
    public static final RegistryObject<Item> HEAL_STICK = powerStick("heal_stick", UNCOMMON, 15, PowerStickItem.Power.HEAL);
    public static final RegistryObject<Item> SPEED_STICK = powerStick("speed_stick", UNCOMMON, 15, PowerStickItem.Power.SPEED);
    public static final RegistryObject<Item> STRENGTH_STICK = powerStick("strength_stick", UNCOMMON, 15, PowerStickItem.Power.STRENGTH);
    public static final RegistryObject<Item> DAMAGE_STICK = powerStick("damage_stick", UNCOMMON, 16, PowerStickItem.Power.DAMAGE);
    public static final RegistryObject<Item> HYPERJUMP_STICK = powerStick("hyperjump_stick", RARE, 8, PowerStickItem.Power.HYPERJUMP);
    public static final RegistryObject<Item> STICK_OF_THE_GODS = powerStick("stick_of_the_gods", RARE, 8, PowerStickItem.Power.GODS);
    public static final RegistryObject<Item> HEAL_ORB = item("heal_orb", UNCOMMON);
    public static final RegistryObject<Item> SPEED_ORB = item("speed_orb", UNCOMMON);
    public static final RegistryObject<Item> STRENGTH_ORB = item("strength_orb", UNCOMMON);
    public static final RegistryObject<Item> JUMP_ORB = item("jump_orb", UNCOMMON);
    public static final RegistryObject<Item> KNOCKBACK_ORB = item("knockback_orb", UNCOMMON);
    public static final RegistryObject<Item> DISCRETION_AMULET = amulet("discretion_amulet", UNCOMMON, () -> MobEffects.INVISIBILITY, true);
    public static final RegistryObject<Item> VOYANCE_AMULET = amulet("voyance_amulet", UNCOMMON, () -> MobEffects.NIGHT_VISION, false);
    public static final RegistryObject<Item> COMBAT_AMULET = amulet("combat_amulet", UNCOMMON, () -> MobEffects.DAMAGE_BOOST, false);
    public static final RegistryObject<Item> MAGMA_AMULET = amulet("magma_amulet", UNCOMMON, () -> MobEffects.FIRE_RESISTANCE, false);
    public static final RegistryObject<Item> HUNTER_AMULET = amulet("hunter_amulet", UNCOMMON, () -> MobEffects.MOVEMENT_SPEED, false);

    // --- Harvests of the crusher ---------------------------------------------------------------------------------------
    public static final RegistryObject<Item> EGGPLANT = food("eggplant", COMMON, 3, 0.6F);
    public static final RegistryObject<Item> EGGPLANT_SEEDS = seeds("eggplant_seeds", COMMON, () -> ModBlocks.EGGPLANT_CROP.get());
    public static final RegistryObject<Item> CHERVIL = food("chervil", COMMON, 2, 0.6F);
    public static final RegistryObject<Item> CHERVIL_SEEDS = seeds("chervil_seeds", COMMON, () -> ModBlocks.CHERVIL_CROP.get());
    public static final RegistryObject<Item> KIWANO = food("kiwano", UNCOMMON, 4, 0.8F);
    public static final RegistryObject<Item> KIWANO_SEEDS = seeds("kiwano_seeds", UNCOMMON, () -> ModBlocks.KIWANO_CROP.get());
    public static final RegistryObject<Item> ORANGEBLUE = food("orangeblue", RARE, 4, 1.0F);
    public static final RegistryObject<Item> ORANGEBLUE_SEEDS = seeds("orangeblue_seeds", RARE, () -> ModBlocks.ORANGEBLUE_CROP.get());

    // --- Food and potions ----------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> PALA_APPLE = register("pala_apple", () -> new Item(new Item.Properties().rarity(UNCOMMON).food(new FoodProperties.Builder()
            .nutrition(9).saturationMod(1.2F).alwaysEat().effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1)
            .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1), 1).effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1), 1).build())));
    public static final RegistryObject<Item> XP_BERRY = snack("xp_berry", UNCOMMON, 2, () -> new MobEffectInstance(MobEffects.LUCK, 600));
    public static final RegistryObject<Item> FLASK_BOTTLE = register("flask_bottle", () -> new FlaskItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> EXTRACTOR = register("extractor", () -> new BlockItem(ModBlocks.EXTRACTOR.get(), new Item.Properties().rarity(UNCOMMON).durability(ExtractorBlock.USES)));
    public static final RegistryObject<Item> GLUEBALL_PATTERN = item("glueball_pattern");
    public static final RegistryObject<Item> GREEN_GLUEBALL = glueball("green_glueball", Glueball.GREEN);
    public static final RegistryObject<Item> BLUE_GLUEBALL = glueball("blue_glueball", Glueball.BLUE);
    public static final RegistryObject<Item> YELLOW_GLUEBALL = glueball("yellow_glueball", Glueball.YELLOW);
    public static final RegistryObject<Item> RED_GLUEBALL = glueball("red_glueball", Glueball.RED);
    public static final RegistryObject<Item> ORANGE_GLUEBALL = glueball("orange_glueball", Glueball.ORANGE);
    public static final RegistryObject<Item> GRAY_GLUEBALL = glueball("gray_glueball", Glueball.GRAY);
    public static final RegistryObject<Item> PURPLE_GLUEBALL = glueball("purple_glueball", Glueball.PURPLE);
    public static final RegistryObject<Item> GREEN_FLASH_GLUEBALL = glueball("green_flash_glueball", Glueball.GREEN_FLASH);
    public static final RegistryObject<Item> GREEN_DARK_GLUEBALL = glueball("green_dark_glueball", Glueball.GREEN_DARK);
    public static final RegistryObject<Item> CYAN_GLUEBALL = glueball("cyan_glueball", Glueball.CYAN);
    public static final RegistryObject<Item> LIGHTNING_POTION = gadget("lightning_potion", UNCOMMON, 16, 100, true, Gadgets::lightning);
    public static final RegistryObject<Item> POTION_LAUNCHER = gadget("potion_launcher", UNCOMMON, 1, 20, false, FieldGadgets::launchPotion);
    public static final RegistryObject<Item> CORRUPTED_POTION = gadget("corrupted_potion", RARE, 16, 100, true, Gadgets::corrupt);
    public static final RegistryObject<Item> CORRUPTED_FREEZE_POTION = gadget("corrupted_freeze_potion", RARE, 16, 100, true, Gadgets::freeze);
    public static final RegistryObject<Item> MAGIC_POTION = drink("magic_potion", UNCOMMON, 1, player -> {
                List<MobEffect> choices = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION, MobEffects.INVISIBILITY, MobEffects.DAMAGE_RESISTANCE);
                player.addEffect(new MobEffectInstance(choices.get(player.getRandom().nextInt(choices.size())), 1200, 1));
            });
    public static final RegistryObject<Item> DOUBLE_XP_POTION = drink("double_xp_potion", UNCOMMON, 1, player -> XpBoost.give(player, 2, 10));
    public static final RegistryObject<Item> CRAZY_MINER_POTION = drink("crazy_miner_potion", UNCOMMON, 1, player -> {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 3600, 2));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600));
            });
    public static final RegistryObject<Item> X10_XP_POTION = drink("x10_xp_potion", EPIC, 1, player -> XpBoost.give(player, 10, 2));
    public static final RegistryObject<Item> BLUE_CANDY = candy("blue_candy", () -> List.of(Job.HUNTER));
    public static final RegistryObject<Item> GREEN_CANDY = candy("green_candy", () -> List.of(Job.ALCHEMIST));
    public static final RegistryObject<Item> PURPLE_CANDY = candy("purple_candy", () -> List.of(Job.MINER));
    public static final RegistryObject<Item> YELLOW_CANDY = candy("yellow_candy", () -> List.of(Job.FARMER));
    public static final RegistryObject<Item> RAINBOW_CANDY = candy("rainbow_candy", () -> List.of(Job.values()));
    public static final RegistryObject<Item> MINER_XP_BOTTLE = jobBottle("miner_xp_bottle", () -> Job.MINER);
    public static final RegistryObject<Item> FARMER_XP_BOTTLE = jobBottle("farmer_xp_bottle", () -> Job.FARMER);
    public static final RegistryObject<Item> HUNTER_XP_BOTTLE = jobBottle("hunter_xp_bottle", () -> Job.HUNTER);
    public static final RegistryObject<Item> ALCHEMIST_XP_BOTTLE = jobBottle("alchemist_xp_bottle", () -> Job.ALCHEMIST);
    public static final RegistryObject<Item> SPEED_APPLE = food("speed_apple", UNCOMMON, 8, 3.3F);
    public static final RegistryObject<Item> CANDY = register("candy", () -> new CandyItem.Wrapped(new Item.Properties().rarity(EPIC)));
    public static final RegistryObject<Item> PREMIUM_XP_BOTTLE = drink("premium_xp_bottle", RARE, 16, player -> {
        if (Profiles.server().is(Toggle.JOBS)) for (Job job : Job.values()) Jobs.give(player, job, 500);
        else player.giveExperiencePoints(800);
    });
    /** Contracts and quests count double. */
    public static final RegistryObject<Item> JOB_QUEST_POTION = drink("job_quest_potion", RARE, 16, QuestBoost::give);
    public static final RegistryObject<Item> POWER_POTION = drink("power_potion", RARE, 1, player -> {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 1));
    });
    public static final RegistryObject<Item> CORRUPTION_IMMUNITY_POTION = drink("corruption_immunity_potion", RARE, 16, player -> Corruption.protect(player, 240));
    public static final RegistryObject<Item> CORRUPTED_ZOMBIE_SPAWN_EGG = register("corrupted_zombie_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_ZOMBIE, 0x47692F, 0xA31FC4, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_SKELETON_SPAWN_EGG = register("corrupted_skeleton_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_SKELETON, 0xBEBEBE, 0xA31FC4, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_SLIME_SPAWN_EGG = register("corrupted_slime_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_SLIME, 0x8D3FB0, 0x2A0A3C, new Item.Properties()));
    public static final RegistryObject<Item> CHOCOLATE_MILK = drink("chocolate_milk", UNCOMMON, 16, player -> {
                player.removeAllEffects();
                player.getFoodData().eat(4, 0.6F);
            });
    public static final RegistryObject<Item> DOUBLE_ICE_CREAM = snack("double_ice_cream", RARE, 6, () -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600));
    public static final RegistryObject<Item> GALETTE = snack("galette", RARE, 8, () -> new MobEffectInstance(MobEffects.DIG_SPEED, 600));

    // --- Arrows --------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> FROST_ARROW = arrow("frost_arrow", UNCOMMON, (arrow, target) -> {
                target.setTicksFrozen(target.getTicksRequiredToFreeze() + 100);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            });
    public static final RegistryObject<Item> POISON_ARROW = arrow("poison_arrow", UNCOMMON, (arrow, target) -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 100)));
    public static final RegistryObject<Item> SLOWNESS_ARROW = arrow("slowness_arrow", UNCOMMON, (arrow, target) -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 1)));
    public static final RegistryObject<Item> SWITCH_ARROW = arrow("switch_arrow", RARE, ModArrowEntity::swapWithOwner);
    public static final RegistryObject<Item> WITHER_ARROW = arrow("wither_arrow", RARE, (arrow, target) -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1)));

    // --- Buckets -------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> ANGELIC_WATER_BUCKET = bucket("angelic_water_bucket", ModFluids.ANGELIC_WATER);
    public static final RegistryObject<Item> SULFURIC_WATER_BUCKET = bucket("sulfuric_water_bucket", ModFluids.SULFURIC_WATER);

    // --- Keys, tickets and event items ---------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_KEY = item("amethyst_key");
    public static final RegistryObject<Item> TITANE_KEY = item("titane_key");
    public static final RegistryObject<Item> PALADIUM_KEY = item("paladium_key", UNCOMMON);
    public static final RegistryObject<Item> ENDIUM_KEY = item("endium_key", RARE);
    public static final RegistryObject<Item> CORRUPTED_TICKET = item("corrupted_ticket", RARE);
    public static final RegistryObject<Item> GIFT = gadget("gift", RARE, 16, 10, true, Gadgets::openGift);
    public static final RegistryObject<Item> MANELIOS_KEY = register("manelios_key", () -> new BossKeyItem(new Item.Properties().rarity(RARE).stacksTo(16), BossKind.MANELIOS));
    public static final RegistryObject<Item> NIMBRIA_KEY = register("nimbria_key", () -> new BossKeyItem(new Item.Properties().rarity(RARE).stacksTo(16), BossKind.NIMBRIA));
    public static final RegistryObject<Item> TALIKUS_KEY = register("talikus_key", () -> new BossKeyItem(new Item.Properties().rarity(RARE).stacksTo(16), BossKind.TALIKUS));
    public static final RegistryObject<Item> VITALYS_KEY = register("vitalys_key", () -> new BossKeyItem(new Item.Properties().rarity(RARE).stacksTo(16), BossKind.VITALYS));
    public static final RegistryObject<Item> VORAGOS_KEY = register("voragos_key", () -> new BossKeyItem(new Item.Properties().rarity(EPIC).stacksTo(16), BossKind.VORAGOS));
    public static final RegistryObject<Item> MARCH_TICKET = item("march_ticket", RARE);
    public static final RegistryObject<Item> MAY_TICKET = item("may_ticket", RARE);
    public static final RegistryObject<Item> SEPTEMBER_TICKET = item("september_ticket", RARE);
    public static final RegistryObject<Item> AUGUST_TICKET = item("august_ticket", RARE);
    public static final RegistryObject<Item> JULY_TICKET = item("july_ticket", RARE);
    public static final RegistryObject<Item> EASTER_TICKET = item("easter_ticket", RARE);
    public static final RegistryObject<Item> JUNE_TICKET = item("june_ticket", RARE);
    public static final RegistryObject<Item> MOON_PIECE = gadget("moon_piece", RARE, 16, 100, true, Gadgets::feelTheMoon);

    // --- Legendary stones and voidstones -------------------------------------------------------------------------------
    public static final RegistryObject<Item> MONEY_STONE = item("money_stone", UNCOMMON, 1);
    public static final RegistryObject<Item> LEGENDARY_STONE_OF_CHAOS = legendaryStone("legendary_stone_of_chaos", LegendaryStoneItem.Power.CHAOS);
    public static final RegistryObject<Item> LEGENDARY_STONE_OF_FORTUNE = legendaryStone("legendary_stone_of_fortune", LegendaryStoneItem.Power.FORTUNE);
    public static final RegistryObject<Item> LEGENDARY_STONE_OF_TELEPORTATION = legendaryStone("legendary_stone_of_teleportation", LegendaryStoneItem.Power.TELEPORTATION);
    public static final RegistryObject<Item> LEGENDARY_STONE_OF_JOBS = legendaryStone("legendary_stone_of_jobs", LegendaryStoneItem.Power.JOBS);
    public static final RegistryObject<Item> LEGENDARY_STONE_OF_POWER = legendaryStone("legendary_stone_of_power", LegendaryStoneItem.Power.POWER);
    public static final RegistryObject<Item> LEGENDARY_STONE_OF_INVISIBILITY = legendaryStone("legendary_stone_of_invisibility", LegendaryStoneItem.Power.INVISIBILITY);
    public static final RegistryObject<Item> LEGENDARY_STONE_RANDOM = legendaryStone("legendary_stone_random", LegendaryStoneItem.Power.RANDOM);
    public static final RegistryObject<Item> CORRUPTED_LEGENDARY_STONE = legendaryStone("corrupted_legendary_stone", LegendaryStoneItem.Power.CORRUPTED);
    public static final RegistryObject<Item> HALLOWEEN_STONE = legendaryStone("halloween_stone", LegendaryStoneItem.Power.HALLOWEEN);
    public static final RegistryObject<Item> SHATTERED_HALLOWEEN_STONE = legendaryStone("shattered_halloween_stone", LegendaryStoneItem.Power.SHATTERED);
    public static final RegistryObject<Item> CHRISTMAS_STONE = legendaryStone("christmas_stone", LegendaryStoneItem.Power.CHRISTMAS);
    public static final RegistryObject<Item> VOIDSTONE = register("voidstone", () -> new SwitchableItem(new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> MINAGE_VOIDSTONE = register("minage_voidstone", () -> new SwitchableItem(new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> CAPTURE_STONE = register("capture_stone", () -> new CaptureStoneItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16)));

    // --- Unclaim finders and gadgets -----------------------------------------------------------------------------------
    public static final RegistryObject<Item> AMETHYST_SEEDPLANTER = seedplanter("amethyst_seedplanter", COMMON, 1999, 3, () -> AMETHYST_INGOT.get());
    public static final RegistryObject<Item> TITANE_SEEDPLANTER = seedplanter("titane_seedplanter", COMMON, 2999, 3, () -> TITANE_INGOT.get());
    public static final RegistryObject<Item> HANG_GLIDER = register("hang_glider", () -> new HangGliderItem(new Item.Properties().durability(600)));
    public static final RegistryObject<Item> PALADIUM_SEEDPLANTER = seedplanter("paladium_seedplanter", COMMON, 4999, 5, () -> PALADIUM_INGOT.get());
    public static final RegistryObject<Item> GREEN_PALADIUM_SEEDPLANTER = seedplanter("green_paladium_seedplanter", UNCOMMON, 4999, 5, () -> GREEN_PALADIUM_INGOT.get());
    public static final RegistryObject<Item> ENDIUM_SEEDPLANTER = seedplanter("endium_seedplanter", EPIC, 5999, 7, () -> ENDIUM_INGOT.get());
    public static final RegistryObject<Item> EXTRAPOLATED_BUCKET = gadget("extrapolated_bucket", UNCOMMON, 16, 40, false, FieldGadgets::drain);
    public static final RegistryObject<Item> ENDIUM_BATTERY = register("endium_battery", () -> new Item(new Item.Properties().rarity(RARE).stacksTo(16)) {
        /** Twice a block of coal. */
        @Override
        public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> type) {
            return 32000;
        }
    });
    public static final RegistryObject<Item> CORRUPTED_CHRONOMETER = register("corrupted_chronometer", () -> new ChronometerItem(new Item.Properties().rarity(EPIC).stacksTo(1)));
    public static final RegistryObject<Item> MAGICAL_TOOL = register("magical_tool", () -> new MagicalToolItem(new Item.Properties().rarity(UNCOMMON).stacksTo(1)));
    public static final RegistryObject<Item> MAGNET = register("magnet", () -> new MagnetItem(new Item.Properties()));
    public static final RegistryObject<Item> GREEN_UNCLAIM_FINDER = unclaimFinder("green_unclaim_finder", UNCOMMON, 0);
    public static final RegistryObject<Item> ORANGE_UNCLAIM_FINDER = unclaimFinder("orange_unclaim_finder", UNCOMMON, 1);
    public static final RegistryObject<Item> RED_UNCLAIM_FINDER = unclaimFinder("red_unclaim_finder", UNCOMMON, 2);
    public static final RegistryObject<Item> BLUE_UNCLAIM_FINDER = unclaimFinder("blue_unclaim_finder", RARE, 3);
    public static final RegistryObject<Item> AMETHYST_COBBLEBREAKER_UPGRADE = item("amethyst_cobblebreaker_upgrade", UNCOMMON, 1);
    public static final RegistryObject<Item> TITANE_COBBLEBREAKER_UPGRADE = item("titane_cobblebreaker_upgrade", UNCOMMON, 1);
    public static final RegistryObject<Item> PALADIUM_COBBLEBREAKER_UPGRADE = item("paladium_cobblebreaker_upgrade", RARE, 1);
    public static final RegistryObject<Item> RADIO = gadget("radio", UNCOMMON, 1, 200, false, Radios::listen);
    public static final RegistryObject<Item> PARALYZING_RADIO = gadget("paralyzing_radio", RARE, 1, 12000, false, Radios::paralyse);
    public static final RegistryObject<Item> ADMIN_RADIO = gadget("admin_radio", EPIC, 1, 0, false, Radios::choose);
    public static final RegistryObject<Item> VOLLEY_BALL = gadget("volley_ball", COMMON, 16, 10, true, (player, stack) -> {
        VolleyBallEntity ball = new VolleyBallEntity(player.level(), player);
        ball.shootFromRotation(player, player.getXRot(), player.getYRot(), -10.0F, 0.8F, 0.5F);
        return player.level().addFreshEntity(ball);
    });
    public static final RegistryObject<Item> BIONIC_SNOWBALL = gadget("bionic_snowball", RARE, 16, 10, true, FieldGadgets::throwBionicSnowball);
    public static final RegistryObject<Item> BLAZE_AND_STEEL = register("blaze_and_steel", () -> new FlintAndSteelItem(new Item.Properties().durability(512).rarity(UNCOMMON).fireResistant()));
    public static final RegistryObject<Item> CHUNK_ANALYSER = gadget("chunk_analyser", RARE, 1, 100, false, FieldGadgets::analyseChunk);
    public static final RegistryObject<Item> DOLPHIN_NOISE_BOX = gadget("dolphin_noise_box", RARE, 1, 1800, false, FieldGadgets::callDolphins);
    public static final RegistryObject<Item> DRUM = gadget("drum", RARE, 1, 1200, false, FieldGadgets::beatDrum);
    public static final RegistryObject<Item> INFERNAL_KNOCKER = gadget("infernal_knocker", UNCOMMON, 1, 300, false, FieldGadgets::knock);
    public static final RegistryObject<Item> SPAWNER_FINDER = gadget("spawner_finder", RARE, 1, 100, false, Gadgets::findSpawner);
    public static final RegistryObject<Item> POCKET_ENDER_CHEST = gadget("pocket_ender_chest", EPIC, 1, 20, false, Gadgets::openEnderChest);

    // --- Wither, pets and mobs -----------------------------------------------------------------------------------------
    public static final RegistryObject<Item> ENDIUM_NAMETAG = register("endium_nametag", () -> new NameTagItem(new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> TUSK = item("tusk", RARE);
    // The caves of Fallendor
    public static final RegistryObject<Item> GAS_MASK = register("gas_mask", () -> new CaveArmorItem("gas_mask", ArmorItem.Type.HELMET, new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> DIVING_HELMET = register("diving_helmet", () -> new CaveArmorItem("diving", ArmorItem.Type.HELMET, new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> DIVING_CHESTPLATE = register("diving_chestplate", () -> new CaveArmorItem("diving", ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> DIVING_LEGGINGS = register("diving_leggings", () -> new CaveArmorItem("diving", ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> DIVING_BOOTS = register("diving_boots", () -> new CaveArmorItem("diving", ArmorItem.Type.BOOTS, new Item.Properties().rarity(UNCOMMON)));
    public static final RegistryObject<Item> THERMAL_HELMET = register("thermal_helmet", () -> new CaveArmorItem("thermal", ArmorItem.Type.HELMET, new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> THERMAL_CHESTPLATE = register("thermal_chestplate", () -> new CaveArmorItem("thermal", ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> THERMAL_LEGGINGS = register("thermal_leggings", () -> new CaveArmorItem("thermal", ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> THERMAL_BOOTS = register("thermal_boots", () -> new CaveArmorItem("thermal", ArmorItem.Type.BOOTS, new Item.Properties().rarity(RARE)));
    public static final RegistryObject<Item> FILTER = item("filter");
    public static final RegistryObject<Item> OXYGEN_BOTTLE = item("oxygen_bottle", UNCOMMON);
    public static final RegistryObject<Item> COOLANT_CELL = item("coolant_cell", UNCOMMON);
    public static final RegistryObject<Item> COMMON_GEODE = register("common_geode", () -> new GeodeItem(GeodeItem.Rarity.COMMON, false));
    public static final RegistryObject<Item> RARE_GEODE = register("rare_geode", () -> new GeodeItem(GeodeItem.Rarity.RARE, false));
    public static final RegistryObject<Item> EPIC_GEODE = register("epic_geode", () -> new GeodeItem(GeodeItem.Rarity.EPIC, false));
    public static final RegistryObject<Item> LEGENDARY_GEODE = register("legendary_geode", () -> new GeodeItem(GeodeItem.Rarity.LEGENDARY, false));
    public static final RegistryObject<Item> OPENED_COMMON_GEODE = register("opened_common_geode", () -> new GeodeItem(GeodeItem.Rarity.COMMON, true));
    public static final RegistryObject<Item> OPENED_RARE_GEODE = register("opened_rare_geode", () -> new GeodeItem(GeodeItem.Rarity.RARE, true));
    public static final RegistryObject<Item> OPENED_EPIC_GEODE = register("opened_epic_geode", () -> new GeodeItem(GeodeItem.Rarity.EPIC, true));
    public static final RegistryObject<Item> OPENED_LEGENDARY_GEODE = register("opened_legendary_geode", () -> new GeodeItem(GeodeItem.Rarity.LEGENDARY, true));
    // figures of the horns: side of the hole and wear of Paladium, speed of the pickaxes
    public static final RegistryObject<Item> AMETHYST_HORN = register("amethyst_horn", () -> new HornItem(new Item.Properties().durability(3999).rarity(UNCOMMON), "amethyst", 3, 8.5F, 1));
    public static final RegistryObject<Item> TITANE_HORN = register("titane_horn", () -> new HornItem(new Item.Properties().durability(5999).rarity(UNCOMMON), "titane", 4, 9.5F, 1));
    public static final RegistryObject<Item> PALADIUM_HORN = register("paladium_horn", () -> new HornItem(new Item.Properties().durability(9999).rarity(RARE), "paladium", 5, 13.5F, 4));
    public static final RegistryObject<Item> MOUNT_GEMSTONE = register("mount_gemstone", () -> new MountGemItem(new Item.Properties().stacksTo(1).rarity(RARE)));
    public static final RegistryObject<Item> BANDAGE = item("bandage", UNCOMMON);
    public static final RegistryObject<Item> ELEPHANT_EGG = register("elephant_egg", () -> new ForgeSpawnEggItem(ModEntities.ELEPHANT, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> SNAIL_SHELL = item("snail_shell", UNCOMMON);
    public static final RegistryObject<Item> WING = item("wing");
    public static final RegistryObject<Item> AMETHYST_SNAIL_SHELL = item("amethyst_snail_shell", RARE);
    public static final RegistryObject<Item> TITANE_SNAIL_SHELL = item("titane_snail_shell", RARE);
    public static final RegistryObject<Item> PALADIUM_SNAIL_SHELL = item("paladium_snail_shell", RARE);
    public static final RegistryObject<Item> CORRUPTED_PARASITE = item("corrupted_parasite", UNCOMMON);
    public static final RegistryObject<Item> CORRUPTED_SKULL = item("corrupted_skull", RARE);
    public static final RegistryObject<Item> WITHER_DUST = item("wither_dust", RARE);
    public static final RegistryObject<Item> PET_SNACK = item("pet_snack", UNCOMMON);
    public static final RegistryObject<Item> FUNNY_WITHER_GEM = register("funny_wither_gem", () -> new WitherGemItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16), WitherKind.FUNNY));
    public static final RegistryObject<Item> WITHER_GEM = register("wither_gem", () -> new WitherGemItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16), WitherKind.NORMAL));
    public static final RegistryObject<Item> PASSIVE_WITHER_GEM = register("passive_wither_gem", () -> new WitherGemItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16), WitherKind.PASSIVE));
    public static final RegistryObject<Item> THIRSTY_WITHER_GEM = register("thirsty_wither_gem", () -> new WitherGemItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16), WitherKind.THIRSTY));
    public static final RegistryObject<Item> PREDATOR_WITHER_GEM = register("predator_wither_gem", () -> new WitherGemItem(new Item.Properties().rarity(RARE).stacksTo(16), WitherKind.PREDATOR));
    public static final RegistryObject<Item> SUPREME_WITHER_GEM = register("supreme_wither_gem", () -> new WitherGemItem(new Item.Properties().rarity(EPIC).stacksTo(16), WitherKind.SUPREME));
    public static final RegistryObject<Item> SMALL_PET_XP = item("small_pet_xp", UNCOMMON);
    public static final RegistryObject<Item> MEDIUM_PET_XP = item("medium_pet_xp", UNCOMMON);
    public static final RegistryObject<Item> BIG_PET_XP = item("big_pet_xp", RARE);
    public static final RegistryObject<Item> RESISTANCE_WITHER_UPGRADE = register("resistance_wither_upgrade", () -> new WitherUpgradeItem(new Item.Properties().rarity(RARE).stacksTo(16), WitherUpgradeItem.Upgrade.RESISTANCE));
    public static final RegistryObject<Item> FURTIVE_WITHER_UPGRADE = register("furtive_wither_upgrade", () -> new WitherUpgradeItem(new Item.Properties().rarity(RARE).stacksTo(16), WitherUpgradeItem.Upgrade.FURTIVE));
    public static final RegistryObject<Item> SLIMY_WITHER_UPGRADE = register("slimy_wither_upgrade", () -> new WitherUpgradeItem(new Item.Properties().rarity(RARE).stacksTo(16), WitherUpgradeItem.Upgrade.SLIMY));
    public static final RegistryObject<Item> CRAB_EGG = register("crab_egg", () -> new PetEggItem(new Item.Properties().rarity(RARE).stacksTo(16)));
    public static final RegistryObject<Item> LASSO = gadget("lasso", UNCOMMON, 16, 30, false, FieldGadgets::throwLasso);
    public static final RegistryObject<Item> PLAYER_SADDLE = register("player_saddle", () -> new PlayerSaddleItem(new Item.Properties().rarity(RARE).stacksTo(1)));

    // --- Runes, contracts and keyring --------------------------------------------------------------------------
    public static final RegistryObject<Item> COMMON_RUNE_FRAGMENT = item("common_rune_fragment", COMMON);
    public static final RegistryObject<Item> RARE_RUNE_FRAGMENT = item("rare_rune_fragment", UNCOMMON);
    public static final RegistryObject<Item> COMMON_RUNE = rune("common_rune", 1);
    public static final RegistryObject<Item> RARE_RUNE = rune("rare_rune", 2);
    public static final RegistryObject<Item> EPIC_RUNE = rune("epic_rune", 3);
    public static final RegistryObject<Item> LEGENDARY_RUNE = rune("legendary_rune", 4);
    public static final RegistryObject<Item> PARCHMENT = register("parchment", () -> new ContractItem.Parchment(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SCROLL = register("scroll", () -> new ContractItem(new Item.Properties().stacksTo(1).rarity(UNCOMMON)));
    public static final RegistryObject<Item> KEYRING = register("keyring", () -> new KeyringItem(new Item.Properties().stacksTo(1).rarity(UNCOMMON)));

    // --- Music discs ---------------------------------------------------------------------------------------------------
    public static final RegistryObject<Item> FUZEIII_DISC = disc("fuzeiii_disc", RARE, 3, ModSounds.ON_M_APPELLE_FUZEIII, 2700);
    public static final RegistryObject<Item> FUZE_REINE_DES_NEIGES_DISC = disc("fuze_reine_des_neiges_disc", RARE, 5, ModSounds.FUZE_REINE_DES_NEIGES, 4280);
    public static final RegistryObject<Item> KUMIZ_DISC = disc("kumiz_disc", RARE, 13, ModSounds.KUMIZ, 3160);
    public static final RegistryObject<Item> MII_CHALLENGE_DISC = disc("mii_challenge_disc", RARE, 9, ModSounds.MII_CHALLENGE, 1020);
    public static final RegistryObject<Item> ROULETTE_PALADIUM_DISC = disc("roulette_paladium_disc", RARE, 6, ModSounds.ROULETTE_PALADIUM, 2840);
    public static final RegistryObject<Item> CHRISTMAS_DISC = disc("christmas_disc", UNCOMMON, 13, ModSounds.CHRISTMAS, 2980);
    public static final RegistryObject<Item> PALADIUM_GO_DISC = disc("paladium_go_disc", RARE, 14, ModSounds.PALADIUM_GO, 2220);
    public static final RegistryObject<Item> PALADIUM_BEST_SONG_DISC = disc("paladium_best_song_disc", RARE, 15, ModSounds.PALADIUM_BEST_SONG, 700);
    public static final RegistryObject<Item> HALLOWEEN_DISC = disc("halloween_disc", UNCOMMON, 14, ModSounds.HALLOWEEN, 1480);
    public static final RegistryObject<Item> REFUZAY_DISC = disc("refuzay_disc", RARE, 1, ModSounds.REFUZAY, 3040);
    public static final RegistryObject<Item> NATIONS_GLORY_DISC = register("nations_glory_disc", NationsGloryDiscItem::new);

    private ModItems() {}

    private static RegistryObject<Item> glueball(String id, Glueball ball) {
        RegistryObject<Item> item = register(id, () -> new GlueballItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16), ball));
        GLUEBALLS.put(ball, item);
        return item;
    }

    private static RegistryObject<Item> compass(String id, Rarity rarity, MetalCompassItem.Quest quest) {
        return register(id, () -> new MetalCompassItem(quest, new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    private static RegistryObject<Item> register(String id, Supplier<? extends Item> factory) {
        return ITEMS.register(id, factory);
    }

    /** An item without a function of its own. */
    private static RegistryObject<Item> item(String id) {
        return item(id, COMMON, 64);
    }

    private static RegistryObject<Item> item(String id, Rarity rarity) {
        return item(id, rarity, 64);
    }

    private static RegistryObject<Item> item(String id, Rarity rarity, int stackSize) {
        return register(id, () -> new Item(new Item.Properties().rarity(rarity).stacksTo(stackSize)));
    }

    private static RegistryObject<Item> food(String id, Rarity rarity, int nutrition, float saturation) {
        return register(id, () -> new Item(new Item.Properties().rarity(rarity)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).alwaysEat().build())));
    }

    private static RegistryObject<Item> sword(String id, Rarity rarity, Tier tier, float attackSpeed) {
        return register(id, () -> new ModSwordItem(tier, 3, attackSpeed, new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> pickaxe(String id, Rarity rarity, Tier tier, float attackSpeed) {
        return register(id, () -> new PickaxeItem(tier, 1, attackSpeed, new Item.Properties().rarity(rarity)) {
            @Override
            public int getMaxDamage(ItemStack stack) {
                return RecentStats.durability(this, super.getMaxDamage(stack));
            }

            @Override
            public float getDestroySpeed(ItemStack stack, BlockState state) {
                return RecentStats.miningSpeed(this, super.getDestroySpeed(stack, state));
            }
        });
    }

    private static RegistryObject<Item> axe(String id, Rarity rarity, Tier tier, float attackSpeed) {
        return register(id, () -> new AxeItem(tier, 1, attackSpeed, new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> shovel(String id, Rarity rarity, Tier tier, float attackSpeed) {
        return register(id, () -> new ShovelItem(tier, 1, attackSpeed, new Item.Properties().rarity(rarity)));
    }

    /** Tills a square of {@code area} blocks a side. */
    private static RegistryObject<Item> radiusHoe(String id, Rarity rarity, Tier tier, int area) {
        return register(id, () -> new RadiusHoeItem(tier, 0, -3.0F, new Item.Properties().rarity(rarity), area));
    }

    private static RegistryObject<Item> hammer(String id, Rarity rarity, Tier tier, float attackSpeed) {
        return register(id, () -> new ModifiableHammerItem(tier, 1, attackSpeed, new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> excavator(String id, Rarity rarity, Tier tier, float attackSpeed) {
        return register(id, () -> new ModifiableExcavatorItem(tier, 1, attackSpeed, new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> fishingRod(String id, Rarity rarity, int durability, int enchantmentValue, Supplier<Item> repairItem) {
        return register(id, () -> new ModFishingRodItem(new Item.Properties().durability(durability).rarity(rarity), enchantmentValue, repairItem));
    }

    private static RegistryObject<Item> legendary(String id, ArmorItem.Type type, int durability, String texture, LegendaryArmorItem.Bonus... bonuses) {
        return register(id, () -> new LegendaryArmorItem(ModArmorMaterial.LEGENDARY, type, durability, texture, new Item.Properties().rarity(RARE), bonuses));
    }

    private static RegistryObject<Item> armor(String id, Rarity rarity, ModArmorMaterial material, ArmorItem.Type type) {
        return register(id, () -> new ArmorItem(material, type, new Item.Properties().rarity(rarity)) {
            @Override
            public int getMaxDamage(ItemStack stack) {
                return RecentStats.durability(this, super.getMaxDamage(stack));
            }
        });
    }

    private static RegistryObject<Item> prototype(String id, Rarity rarity, ModArmorMaterial material, ArmorItem.Type type) {
        return register(id, () -> new PrototypeArmorItem(material, type, new Item.Properties().rarity(rarity)));
    }

    /** Quick to eat, even without hunger, with an effect. */
    private static RegistryObject<Item> snack(String id, Rarity rarity, int nutrition, Supplier<MobEffectInstance> effect) {
        return register(id, () -> new Item(new Item.Properties().rarity(rarity).food(new FoodProperties.Builder()
                .nutrition(nutrition).saturationMod(0.3F).alwaysEat().fast().effect(effect, 1.0F).build())));
    }

    private static RegistryObject<Item> candy(String id, Supplier<List<Job>> jobs) {
        return register(id, () -> new CandyItem(new Item.Properties().rarity(RARE), jobs));
    }

    private static RegistryObject<Item> drink(String id, Rarity rarity, int stackSize, Consumer<ServerPlayer> onDrunk) {
        return register(id, () -> new DrinkItem(new Item.Properties().rarity(rarity).stacksTo(stackSize).craftRemainder(Items.GLASS_BOTTLE), onDrunk));
    }

    /** Experience for a job, or plain experience in a world without jobs. */
    private static RegistryObject<Item> jobBottle(String id, Supplier<Job> job) {
        return register(id, () -> new DrinkItem(new Item.Properties().rarity(UNCOMMON).stacksTo(16).craftRemainder(Items.GLASS_BOTTLE), player -> {
            if (Profiles.server().is(Toggle.JOBS)) Jobs.give(player, job.get(), 500);
            else player.giveExperiencePoints(150);
        }));
    }

    private static RegistryObject<Item> rune(String id, int tier) {
        return register(id, () -> new RuneItem(new Item.Properties().stacksTo(1), tier));
    }

    private static RegistryObject<Item> gadget(String id, Rarity rarity, int stackSize, int cooldownTicks, boolean consumed, GadgetItem.Action action) {
        return register(id, () -> new GadgetItem(new Item.Properties().rarity(rarity).stacksTo(stackSize), cooldownTicks, consumed, action));
    }

    private static RegistryObject<Item> legendaryStone(String id, LegendaryStoneItem.Power power) {
        return register(id, () -> new LegendaryStoneItem(new Item.Properties().rarity(RARE).fireResistant(), power));
    }

    private static RegistryObject<Item> amulet(String id, Rarity rarity, Supplier<MobEffect> effect, boolean onlySneaking) {
        return register(id, () -> new AmuletItem(new Item.Properties().stacksTo(1).rarity(rarity), effect, onlySneaking));
    }

    private static RegistryObject<Item> arrow(String id, Rarity rarity, ModArrowItem.Hit hit) {
        return register(id, () -> new ModArrowItem(new Item.Properties().rarity(rarity), hit));
    }

    /** Sows a square of {@code area} blocks a side. */
    private static RegistryObject<Item> seedplanter(String id, Rarity rarity, int durability, int area, Supplier<Item> repairItem) {
        return register(id, () -> new SeedplanterItem(new Item.Properties().durability(durability).rarity(rarity), area, repairItem));
    }

    private static RegistryObject<Item> seeds(String id, Rarity rarity, Supplier<? extends Block> crop) {
        return register(id, () -> new ItemNameBlockItem(crop.get(), new Item.Properties().rarity(rarity)));
    }

    /** Looks for what is stored in a square of chunks, {@code radius} on each side of the player. */
    private static RegistryObject<Item> unclaimFinder(String id, Rarity rarity, int radius) {
        return register(id, () -> new UnclaimFinderItem(new Item.Properties().rarity(rarity), radius));
    }

    private static RegistryObject<Item> powerStick(String id, Rarity rarity, int uses, PowerStickItem.Power power) {
        return register(id, () -> new PowerStickItem(new Item.Properties().durability(uses).rarity(rarity), power));
    }

    private static RegistryObject<Item> ring(String id, Rarity rarity, RingSize size) {
        return register(id, () -> new RingItem(size, rarity, id.substring(0, id.indexOf(size.name().toLowerCase(java.util.Locale.ROOT)) - 1)));
    }

    private static RegistryObject<Item> backpack(String id, Rarity rarity, int storageSlots, int ringLines, int color) {
        return register(id, () -> new BackpackItem(new Item.Properties().rarity(rarity), storageSlots, ringLines, color));
    }

    /** Places up to {@code maxBlocks} blocks at once. */
    private static RegistryObject<Item> wand(String id, Rarity rarity, int maxBlocks, int color) {
        return register(id, () -> new BuilderWandItem(maxBlocks, color, rarity));
    }

    /** {@code power} is the explosion power: a block of TNT has 4. */
    private static RegistryObject<Item> dynamite(String id, Rarity rarity, float power, double extraKnockback) {
        return register(id, () -> new DynamiteItem(new Item.Properties().rarity(rarity), power, extraKnockback));
    }

    private static RegistryObject<Item> bucket(String id, Supplier<FlowingFluid> fluid) {
        return register(id, () -> new BucketItem(fluid, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).rarity(UNCOMMON)));
    }

    private static RegistryObject<Item> disc(String id, Rarity rarity, int comparatorSignal, Supplier<SoundEvent> sound, int ticks) {
        return register(id, () -> new RecordItem(comparatorSignal, sound, new Item.Properties().stacksTo(1).rarity(rarity), ticks));
    }
}
