package net.mew.repalamod.registry;

import net.mew.repalamod.content.alignment.CampPropBlock;
import static net.minecraft.world.item.Rarity.COMMON;
import static net.minecraft.world.item.Rarity.EPIC;
import static net.minecraft.world.item.Rarity.RARE;
import static net.minecraft.world.item.Rarity.UNCOMMON;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.event.EventBlock;
import net.mew.repalamod.content.event.EventKind;
import net.mew.repalamod.content.alchemy.CauldronBlock;
import net.mew.repalamod.content.alchemy.ExtractorBlock;
import net.mew.repalamod.content.alchemy.GlueBlock;
import net.mew.repalamod.content.alchemy.TappedLogBlock;
import net.mew.repalamod.content.anvil.MetalAnvilBlock;
import net.mew.repalamod.content.bedrock.ShownItem;
import net.mew.repalamod.content.block.ElevatorBlock;
import net.mew.repalamod.content.block.FertileSoilBlock;
import net.mew.repalamod.content.finder.HomeFinderBlock;
import net.mew.repalamod.content.mining.MiningWorld;
import net.mew.repalamod.content.travel.GateBlock;
import net.mew.repalamod.content.block.RedstoneObsidianBlock;
import net.mew.repalamod.content.block.UnstableOreBlock;
import net.mew.repalamod.content.block.XpBushBlock;
import net.mew.repalamod.content.block.XpOreBlock;
import net.mew.repalamod.content.expedition.ExpeditionGateBlock;
import net.mew.repalamod.content.machine.FastHopperBlock;
import net.mew.repalamod.content.portal.MetalPortalBlock;
import net.mew.repalamod.content.safe.SafeBlock;
import net.mew.repalamod.content.block.CaveBlock;
import net.mew.repalamod.content.block.FacingBlock;
import net.mew.repalamod.content.block.MetalSpawnerBlock;
import net.mew.repalamod.content.block.ModCropBlock;
import net.mew.repalamod.content.block.MysticalBookshelfBlock;
import net.mew.repalamod.content.block.ModFlowerBlock;
import net.mew.repalamod.content.block.ModSaplingBlock;
import net.mew.repalamod.content.block.OreBlock;
import net.mew.repalamod.content.block.SeeThroughBlock;
import net.mew.repalamod.content.block.SlimepadBlock;
import net.mew.repalamod.content.block.SpikeBlock;
import net.mew.repalamod.content.block.TrapObsidianBlock;
import net.mew.repalamod.content.cave.CaveChestBlock;
import net.mew.repalamod.content.cave.GeodeBlock;
import net.mew.repalamod.content.cave.GeodeCrackerEntity;
import net.mew.repalamod.content.cave.GeodeCrusherEntity;
import net.mew.repalamod.content.cave.GeodeMachineBlock;
import net.mew.repalamod.content.chest.MetalChestBlock;
import net.mew.repalamod.content.chest.MetalChestItem;
import net.mew.repalamod.content.corruption.CorruptedBlock;
import net.mew.repalamod.content.corruption.PurificationEntity;
import net.mew.repalamod.content.dungeon.VaultBlock;
import net.mew.repalamod.content.expedition.DungeonBarsBlock;
import net.mew.repalamod.content.expedition.DungeonChestBlock;
import net.mew.repalamod.content.explosive.ModTntBlock;
import net.mew.repalamod.content.furnace.PalafurnaceBlock;
import net.mew.repalamod.content.golem.FoodMachineEntity;
import net.mew.repalamod.content.golem.GolemBlocks;
import net.mew.repalamod.content.grinder.GrinderBlock;
import net.mew.repalamod.content.lucky.FakePaladiumBlock;
import net.mew.repalamod.content.lucky.LuckyBlock;
import net.mew.repalamod.content.lucky.LuckyDrawerBlock;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.content.machine.CobblebreakerBlock;
import net.mew.repalamod.content.machine.CrusherBlock;
import net.mew.repalamod.content.machine.DrawbridgeBlock;
import net.mew.repalamod.content.machine.MachineBlock;
import net.mew.repalamod.content.machine.PalamachineBlockEntity;
import net.mew.repalamod.content.machine.TankBlock;
import net.mew.repalamod.content.mount.BarnBlock;
import net.mew.repalamod.content.totem.FertilityTotemBlock;
import net.mew.repalamod.content.wither.WitherReceptacleBlock;
import net.mew.repalamod.material.Joinery;
import net.mew.repalamod.material.MetalSet;
import net.mew.repalamod.material.WoodSet;
import net.mew.repalamod.worldgen.WoodTreeGrower;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Every block, with the item that places it. Models, drops, tags and recipes are generated: see the datagen package. */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, RepalamodMod.MODID);
    /** Only the items that place a block. The others are in {@link ModItems}. */
    public static final DeferredRegister<Item> BLOCK_ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, RepalamodMod.MODID);

    // --- Trees -------------------------------------------------------------------------------------------------------
    public static final WoodSet JACARANDA = WoodSet.wood("jacaranda").leaves(0.2F, 0.2F).shiny().register();
    public static final WoodSet JUDEECERCIS = WoodSet.wood("judeecercis").leaves(0.2F, 0.2F).shiny().register();
    public static final WoodSet MAPLE = WoodSet.wood("maple").leaves(0.2F, 0.2F).shiny().register();
    public static final WoodSet OSTRYA = WoodSet.wood("ostrya").rarity(UNCOMMON).leaves(0.2F, 0.2F).shiny().register();
    public static final WoodSet DEAD = WoodSet.wood("dead").register();
    public static final WoodSet WATER_BIRCH = WoodSet.wood("water_birch").rarity(UNCOMMON).sound(SoundType.NETHER_WOOD)
            .leaves(0.2F, 0.2F).register();

    /** Doors, trapdoors, signs and boats of all these woods. */
    public static final List<Joinery> JOINERY = WoodSet.all().stream().map(Joinery::register).toList();

    // --- Storage blocks, stairs and slabs ----------------------------------------------------------------------------
    public static final MetalSet AMETHYST_SET = MetalSet.register("amethyst", COMMON, () -> new Block(metal(6)));
    public static final MetalSet TITANE_SET = MetalSet.register("titane", COMMON, () -> new Block(metal(6)));
    public static final MetalSet PALADIUM_SET = MetalSet.register("paladium", COMMON, () -> new Block(metal(6)));
    public static final MetalSet GREEN_PALADIUM_SET = MetalSet.register("green_paladium", RARE, () -> new Block(metal(8)));
    public static final MetalSet ENDIUM_SET = MetalSet.register("endium", EPIC, () -> new Block(metal(7)));
    public static final MetalSet FINDIUM_SET = MetalSet.register("findium", UNCOMMON, () -> new SeeThroughBlock(metal(6)));

    // --- Ores ----------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> AMETHYST_ORE = ore("amethyst_ore", COMMON, SoundType.STONE, 3, 5, 1, 2);
    public static final RegistryObject<Block> DEEPSLATE_AMETHYST_ORE = ore("deepslate_amethyst_ore", COMMON, SoundType.DEEPSLATE, 4.45F, 7.5F, 1, 2);
    public static final RegistryObject<Block> TITANE_ORE = block("titane_ore", COMMON, SoundType.STONE, 3.05F, 5.5F);
    public static final RegistryObject<Block> DEEPSLATE_TITANE_ORE = block("deepslate_titane_ore", COMMON, SoundType.DEEPSLATE, 4.5F, 7.5F);
    public static final RegistryObject<Block> PALADIUM_ORE = block("paladium_ore", COMMON, SoundType.STONE, 5, 15);
    public static final RegistryObject<Block> DEEPSLATE_PALADIUM_ORE = block("deepslate_paladium_ore", COMMON, SoundType.DEEPSLATE, 6.25F, 16.5F);
    public static final RegistryObject<Block> FINDIUM_ORE = ore("findium_ore", UNCOMMON, SoundType.STONE, 5, 15, 1, 3);
    public static final RegistryObject<Block> TRIXIUM_ORE = ore("trixium_ore", UNCOMMON, SoundType.STONE, 5, 15, 1, 4);
    public static final RegistryObject<Block> INVOKER_ORE = ore("invoker_ore", UNCOMMON, SoundType.STONE, 6.45F, 15.5F, 2, 75);
    public static final RegistryObject<Block> GREEN_PALADIUM_ORE = ore("green_paladium_ore", UNCOMMON, SoundType.STONE, 6, 17, 1, 17);
    public static final RegistryObject<Block> DEEPSLATE_GREEN_PALADIUM_ORE = ore("deepslate_green_paladium_ore", RARE, SoundType.DEEPSLATE, 7, 22, 1, 21);
    public static final RegistryObject<Block> ENDIUM_FRAGMENT_ORE = ore("endium_fragment_ore", RARE, SoundType.STONE, 7.75F, 18.5F, 4, 52);
    public static final RegistryObject<Block> DEEPSLATE_ENDIUM_FRAGMENT_ORE = ore("deepslate_endium_fragment_ore", EPIC, SoundType.DEEPSLATE, 9.25F, 24.5F, 5, 154);
    public static final RegistryObject<Block> CORRUPTED_ORE = block("corrupted_ore", EPIC, SoundType.STONE, 3, 4.5F);
    public static final RegistryObject<Block> DEEPSLATE_AMETHYST_NUGGET_ORE = ore("deepslate_amethyst_nugget_ore", COMMON, SoundType.DEEPSLATE, 4.45F, 7.5F, 0, 2);
    public static final RegistryObject<Block> DEEPSLATE_TITANE_NUGGET_ORE = ore("deepslate_titane_nugget_ore", COMMON, SoundType.DEEPSLATE, 4.45F, 7.5F, 0, 3);
    public static final RegistryObject<Block> DEEPSLATE_PALADIUM_NUGGET_ORE = ore("deepslate_paladium_nugget_ore", COMMON, SoundType.DEEPSLATE, 4.45F, 7.5F, 0, 5);
    public static final RegistryObject<Block> DEEPSLATE_GREEN_PALADIUM_NUGGET_ORE = ore("deepslate_green_paladium_nugget_ore", COMMON, SoundType.DEEPSLATE, 7, 22, 0, 8);
    public static final RegistryObject<Block> AMETHYST_NUGGET_ORE = ore("amethyst_nugget_ore", COMMON, SoundType.STONE, 3, 5, 0, 2);
    public static final RegistryObject<Block> TITANE_NUGGET_ORE = ore("titane_nugget_ore", COMMON, SoundType.STONE, 3.05F, 5.5F, 0, 4);
    public static final RegistryObject<Block> PALADIUM_NUGGET_ORE = ore("paladium_nugget_ore", COMMON, SoundType.STONE, 3, 5, 0, 6);
    public static final RegistryObject<Block> GREEN_PALADIUM_NUGGET_ORE = ore("green_paladium_nugget_ore", UNCOMMON, SoundType.STONE, 6, 17, 0, 8);
    public static final RegistryObject<Block> DEEPSLATE_RANDOM_ORE = ore("deepslate_random_ore", UNCOMMON, SoundType.DEEPSLATE, 7, 22, 2, 8);
    public static final RegistryObject<Block> XP_ORE = register("xp_ore", UNCOMMON, () -> new XpOreBlock(solid(SoundType.STONE, 3, 5)));
    public static final RegistryObject<Block> DEEPSLATE_XP_ORE = register("deepslate_xp_ore", UNCOMMON, () -> new XpOreBlock(solid(SoundType.DEEPSLATE, 4.5F, 6)));

    // --- Obsidians -----------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> BIG_OBSIDIAN = obsidian("big_obsidian", COMMON);
    public static final RegistryObject<Block> POISONOUS_OBSIDIAN = obsidian("poisonous_obsidian", UNCOMMON, 50, 1200, TrapObsidianBlock::poison);
    public static final RegistryObject<Block> LAVA_OBSIDIAN = obsidian("lava_obsidian", UNCOMMON, 50, 1200, TrapObsidianBlock::fire);
    public static final RegistryObject<Block> BOOM_OBSIDIAN = obsidian("boom_obsidian", UNCOMMON, 55, 1200, properties -> TrapObsidianBlock.explosive(properties, 3));
    public static final RegistryObject<Block> MEGA_BOOM_OBSIDIAN = obsidian("mega_boom_obsidian", UNCOMMON, 60, 1250, properties -> TrapObsidianBlock.explosive(properties, 6));
    public static final RegistryObject<Block> WOODEN_SPIKE_OBSIDIAN = obsidian("wooden_spike_obsidian", COMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 1));
    public static final RegistryObject<Block> SLIME_OBSIDIAN = obsidian("slime_obsidian", COMMON, 50, 1200, properties -> new Block(properties.friction(0.98F)));
    public static final RegistryObject<Block> IRON_SPIKE_OBSIDIAN = obsidian("iron_spike_obsidian", COMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 2));
    public static final RegistryObject<Block> GOLDEN_SPIKE_OBSIDIAN = obsidian("golden_spike_obsidian", COMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 1.5F));
    public static final RegistryObject<Block> DIAMOND_SPIKE_OBSIDIAN = obsidian("diamond_spike_obsidian", UNCOMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 3));
    public static final RegistryObject<Block> AMETHYST_SPIKE_OBSIDIAN = obsidian("amethyst_spike_obsidian", UNCOMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 3));
    public static final RegistryObject<Block> TITANE_SPIKE_OBSIDIAN = obsidian("titane_spike_obsidian", UNCOMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 3.5F));
    public static final RegistryObject<Block> PALADIUM_SPIKE_OBSIDIAN = obsidian("paladium_spike_obsidian", UNCOMMON, 50, 1200, properties -> TrapObsidianBlock.spikes(properties, 4));
    public static final RegistryObject<Block> SULFURIC_WATER_OBSIDIAN = obsidian("sulfuric_water_obsidian", COMMON, 50, 1200, TrapObsidianBlock::acid);
    public static final RegistryObject<Block> WITHER_OBSIDIAN = obsidian("wither_obsidian", UNCOMMON, 50, 1200, TrapObsidianBlock::wither);

    // --- Lucky blocks --------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> LUCKY_DRAWER = luckyDrawer("lucky_drawer", COMMON, SoundType.NETHER_WOOD, 25);
    public static final RegistryObject<Block> PALADIUM_LUCKY_BLOCK = lucky("paladium_lucky_block", UNCOMMON, SoundType.METAL, LuckyPool.PALADIUM);
    public static final RegistryObject<Block> CORRUPTED_LUCKY_DRAWER = luckyDrawer("corrupted_lucky_drawer", RARE, SoundType.NETHER_WOOD, 45);
    public static final RegistryObject<Block> FINDIUM_LUCKY_BLOCK = lucky("findium_lucky_block", RARE, SoundType.METAL, LuckyPool.FINDIUM);
    public static final RegistryObject<Block> BLACK_LUCKY_BLOCK = lucky("black_lucky_block", RARE, SoundType.METAL, LuckyPool.BLACK);
    public static final RegistryObject<Block> ENDIUM_LUCKY_BLOCK = lucky("endium_lucky_block", RARE, SoundType.METAL, LuckyPool.PALADIUM);
    // Those of the seasons, in the order of the year
    /** The look of the first versions; it draws from the lucky blocks of every metal. */
    public static final RegistryObject<Block> LEGACY_PALADIUM_LUCKY_BLOCK = lucky("legacy_paladium_lucky_block", RARE, SoundType.METAL, LuckyPool.PALADIUM);
    /** Put by the lucky blocks. */
    public static final RegistryObject<Block> FAKE_PALADIUM_BLOCK = fake("fake_paladium_block");
    public static final RegistryObject<Block> FAKE_GREEN_PALADIUM_BLOCK = fake("fake_green_paladium_block");
    public static final RegistryObject<Block> MARCH_LUCKY_BLOCK = lucky("march_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.MARCH);
    public static final RegistryObject<Block> EASTER_LUCKY_BLOCK = lucky("easter_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.EASTER);
    public static final RegistryObject<Block> MAY_LUCKY_BLOCK = lucky("may_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.MAY);
    public static final RegistryObject<Block> JUNE_LUCKY_BLOCK = lucky("june_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.JUNE);
    public static final RegistryObject<Block> JULY_LUCKY_BLOCK = lucky("july_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.JULY);
    public static final RegistryObject<Block> AUGUST_LUCKY_BLOCK = lucky("august_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.AUGUST);
    public static final RegistryObject<Block> SEPTEMBER_LUCKY_BLOCK = lucky("september_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.SEPTEMBER);
    public static final RegistryObject<Block> HALLOWEEN_LUCKY_BLOCK = lucky("halloween_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.HALLOWEEN);
    public static final RegistryObject<Block> NOVEMBER_LUCKY_BLOCK = lucky("november_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.NOVEMBER);
    public static final RegistryObject<Block> CHRISTMAS_LUCKY_BLOCK = lucky("christmas_lucky_block", UNCOMMON, SoundType.WOOD, LuckyPool.CHRISTMAS);

    // --- Explosives ----------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> KAWAII_TNT = tnt("kawaii_tnt", UNCOMMON, SoundType.GRASS, 0, 5, ModTntBlock.Kind.KAWAII);
    public static final RegistryObject<Block> LESS_KAWAII_TNT = tnt("less_kawaii_tnt", COMMON, SoundType.GRAVEL, 1, 10, ModTntBlock.Kind.LESS_KAWAII);
    public static final RegistryObject<Block> BIG_TNT = tnt("big_tnt", UNCOMMON, SoundType.GRASS, 0, 5, ModTntBlock.Kind.BIG);
    public static final RegistryObject<Block> SPONGE_TNT = tnt("sponge_tnt", UNCOMMON, SoundType.GRASS, 0, 5, ModTntBlock.Kind.SPONGE);
    public static final RegistryObject<Block> ENDIUM_TNT = tnt("endium_tnt", RARE, SoundType.GRASS, 0, 0, ModTntBlock.Kind.ENDIUM);
    public static final RegistryObject<Block> WITHER_TNT = tnt("wither_tnt", RARE, SoundType.GRASS, 0, 5, ModTntBlock.Kind.WITHER);

    // --- Machines ------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> GRINDER_BLOCK = register("grinder_block", UNCOMMON, GrinderBlock::new);
    public static final RegistryObject<Block> GRINDER_FRAME_BLOCK = block("grinder_frame_block", COMMON, SoundType.STONE, 1.5F, 7);
    public static final RegistryObject<Block> GRINDER_CASING_BLOCK = block("grinder_casing_block", COMMON, SoundType.STONE, 1.5F, 7.5F);
    public static final RegistryObject<Block> DRAWBRIDGE = register("drawbridge", COMMON, () -> new DrawbridgeBlock(solid(SoundType.STONE, 1.5F, 6)));
    public static final RegistryObject<Block> COBBLEBREAKER = register("cobblebreaker", COMMON, () -> new CobblebreakerBlock(solid(SoundType.DEEPSLATE, 3, 6)));
    public static final RegistryObject<Block> PALAMACHINE = register("palamachine", UNCOMMON, () -> new MachineBlock(solid(SoundType.STONE, 3, 6), PalamachineBlockEntity::new));
    public static final RegistryObject<Block> CRUSHER = register("crusher", UNCOMMON, () -> new CrusherBlock(solid(SoundType.METAL, 3, 6).noOcclusion()));
    public static final RegistryObject<Block> PALADIUM_FURNACE = register("paladium_furnace", COMMON, PalafurnaceBlock::new);

    // --- Chests --------------------------------------------------------------------------------------------------------
    /** The number of places is a choice of this mod: the largest window fits the smallest screen. */
    public static final RegistryObject<Block> AMETHYST_CHEST = chest("amethyst_chest", COMMON, 45, 6);
    public static final RegistryObject<Block> TITANE_CHEST = chest("titane_chest", COMMON, 60, 10);
    public static final RegistryObject<Block> PALADIUM_CHEST = chest("paladium_chest", UNCOMMON, 72, 30);
    public static final RegistryObject<Block> GREEN_PALADIUM_CHEST = chest("green_paladium_chest", RARE, 84, 60);
    public static final RegistryObject<Block> ENDIUM_CHEST = chest("endium_chest", EPIC, 96, 1200);

    // --- Spikes and slimepad -------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> WOODEN_SPIKE = spike("wooden_spike", COMMON, 1);
    public static final RegistryObject<Block> IRON_SPIKE = spike("iron_spike", COMMON, 2);
    public static final RegistryObject<Block> GOLDEN_SPIKE = spike("golden_spike", COMMON, 2.5F);
    public static final RegistryObject<Block> DIAMOND_SPIKE = spike("diamond_spike", COMMON, 3);
    public static final RegistryObject<Block> AMETHYST_SPIKE = spike("amethyst_spike", COMMON, 3.5F);
    public static final RegistryObject<Block> TITANE_SPIKE = spike("titane_spike", UNCOMMON, 4);
    public static final RegistryObject<Block> PALADIUM_SPIKE = spike("paladium_spike", UNCOMMON, 5);
    public static final RegistryObject<Block> SLIMEPAD = register("slimepad", COMMON, () -> new SlimepadBlock(Properties.of().mapColor(MapColor.GRASS).sound(SoundType.SLIME_BLOCK).strength(0.5F).noOcclusion().noCollission()));

    // --- Tanks and spawners --------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> GOLDEN_TANK = tank("golden_tank", COMMON, 35);
    public static final RegistryObject<Block> AMETHYST_TANK = tank("amethyst_tank", COMMON, 60);
    public static final RegistryObject<Block> TITANE_TANK = tank("titane_tank", UNCOMMON, 95);
    public static final RegistryObject<Block> PALADIUM_TANK = tank("paladium_tank", UNCOMMON, 135);
    public static final RegistryObject<Block> BROKEN_SPAWNER = register("broken_spawner", UNCOMMON, () -> new Block(solid(SoundType.METAL, 5, 10).noOcclusion()));
    public static final RegistryObject<Block> AMETHYST_SPAWNER = spawner("amethyst_spawner", UNCOMMON, 200, 800);
    public static final RegistryObject<Block> TITANE_SPAWNER = spawner("titane_spawner", UNCOMMON, 160, 600);
    public static final RegistryObject<Block> PALADIUM_SPAWNER = spawner("paladium_spawner", UNCOMMON, 120, 400);
    public static final RegistryObject<Block> ENDIUM_SPAWNER = spawner("endium_spawner", RARE, 80, 240);

    // --- Flowers and saplings ------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> ABSINTHE = flower("absinthe", UNCOMMON, () -> MobEffects.DOLPHINS_GRACE, 2600);
    public static final RegistryObject<Block> HARPAGOPHYTUM = flower("harpagophytum", RARE, () -> MobEffects.REGENERATION, 4200);
    public static final RegistryObject<Block> ACTAEAPACHYPODA = flower("actaeapachypoda", UNCOMMON, () -> MobEffects.HEALTH_BOOST, 2400);
    public static final RegistryObject<Block> CLATHRUSARCHERI = flower("clathrusarcheri", UNCOMMON, () -> MobEffects.DIG_SLOWDOWN, 24000);
    public static final RegistryObject<Block> HUNTER_FLOWER = flower("hunter_flower", RARE, () -> MobEffects.NIGHT_VISION, 6500);
    public static final RegistryObject<Block> MINT_FLOWER = flower("mint_flower", UNCOMMON, () -> MobEffects.SATURATION, 4200);
    public static final RegistryObject<Block> ORTIE = flower("ortie", UNCOMMON, () -> MobEffects.WATER_BREATHING, 7520);
    public static final RegistryObject<Block> SAUGE = flower("sauge", UNCOMMON, () -> MobEffects.DAMAGE_BOOST, 2400);
    public static final RegistryObject<Block> MINERAL_FLOWER = flower("mineral_flower", UNCOMMON, () -> MobEffects.REGENERATION, 7250);
    public static final RegistryObject<Block> LUCKY_FLOWER = flower("lucky_flower", RARE, () -> MobEffects.LUCK, 7850);
    public static final RegistryObject<Block> PALADIUM_FLOWER = flower("paladium_flower", UNCOMMON, () -> MobEffects.DAMAGE_RESISTANCE, 520);
    public static final RegistryObject<Block> ENDIUM_FLOWER = flower("endium_flower", RARE, () -> MobEffects.HERO_OF_THE_VILLAGE, 2500);
    public static final RegistryObject<Block> OSTRYA_SAPLING = register("ostrya_sapling", UNCOMMON, () -> new ModSaplingBlock(new WoodTreeGrower("ostrya_tree_1", true), plant(SoundType.CROP).randomTicks()));
    public static final RegistryObject<Block> MAPLE_SAPLING = sapling("maple_sapling", "maple_tree", true);
    public static final RegistryObject<Block> JACARANDA_SAPLING = sapling("jacaranda_sapling", "jacaranda_tree", true);
    public static final RegistryObject<Block> JUDEECERCIS_SAPLING = sapling("judeecercis_sapling", "judeecercis_tree", true);
    public static final RegistryObject<Block> WATER_BIRCH_SAPLING = sapling("water_birch_sapling", "water_birch_tree", false);
    public static final RegistryObject<Block> CLOVER = flower("clover", COMMON, () -> MobEffects.LUCK, 200);
    public static final RegistryObject<Block> XP_BUSH = register("xp_bush", UNCOMMON, () -> new XpBushBlock(Properties.of().sound(SoundType.GRASS).strength(0.4F).noOcclusion().randomTicks()));

    // --- Crops ---------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> EGGPLANT_CROP = crop("eggplant_crop", () -> ModItems.EGGPLANT_SEEDS.get());
    public static final RegistryObject<Block> CHERVIL_CROP = crop("chervil_crop", () -> ModItems.CHERVIL_SEEDS.get());
    public static final RegistryObject<Block> KIWANO_CROP = crop("kiwano_crop", () -> ModItems.KIWANO_SEEDS.get());
    public static final RegistryObject<Block> ORANGEBLUE_CROP = crop("orangeblue_crop", () -> ModItems.ORANGEBLUE_SEEDS.get());

    // --- Decoration ----------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> TRIXIUM_BLOCK = block("trixium_block", UNCOMMON, SoundType.COPPER, 7, 30);
    public static final RegistryObject<Block> CAVEBLOCK = register("caveblock", UNCOMMON, () -> new CaveBlock(Properties.of().sound(SoundType.METAL).strength(5.0F, 15.0F)));
    public static final RegistryObject<Block> MYSTICAL_BOOKSHELF = register("mystical_bookshelf", UNCOMMON, () -> new MysticalBookshelfBlock(Properties.of().sound(SoundType.WOOD).strength(2, 3)));
    public static final RegistryObject<Block> CORRUPTED_BLOCK = register("corrupted_block", UNCOMMON, () -> new CorruptedBlock(Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.SHROOMLIGHT).strength(1).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> FERTILITY_TOTEM = register("fertility_totem", RARE, () -> new FertilityTotemBlock(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(4, 8).noOcclusion()));
    public static final RegistryObject<Block> PURIFICATION_TABLE = register("purification_table", RARE, () -> new MachineBlock(solid(SoundType.AMETHYST, 3, 6).noOcclusion().lightLevel(state -> 9), PurificationEntity::new));
    public static final RegistryObject<Block> ENDIUM_CAVE_BLOCK = block("endium_cave_block", RARE, SoundType.METAL, 5, 15);
    public static final RegistryObject<Block> GUARDIAN_BOX_FRAME = block("guardian_box_frame", COMMON, SoundType.NETHERRACK, 2, 6);
    public static final RegistryObject<Block> GUARDIAN_BOX_BLOCK = register("guardian_box_block", UNCOMMON, () -> new GolemBlocks.Box(solid(SoundType.NETHER_ORE, 2.25F, 6.5F)));
    /** The heart of the guardian golem, and what goes with it. */
    public static final RegistryObject<Block> GUARDIAN_BLOCK = register("guardian_block", UNCOMMON, () -> new GolemBlocks.Heart(solid(SoundType.METAL, 5, 10)));
    public static final RegistryObject<Block> GUARDIAN_KEEPER = register("guardian_keeper", RARE, () -> new GolemBlocks.Keeper(solid(SoundType.METAL, 5, 10)));
    public static final RegistryObject<Block> FOOD_MACHINE = register("food_machine", UNCOMMON, () -> new MachineBlock(solid(SoundType.STONE, 3, 6).noOcclusion(), FoodMachineEntity::new));

    // --- Dungeons ------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> VAULT = register("vault", RARE, () -> new VaultBlock(Properties.of().sound(SoundType.NETHERITE_BLOCK).strength(-1.0F, 3600000.0F).noLootTable()));

    // --- Safes, portals and other blocks -------------------------------------------------------------------------------
    public static final RegistryObject<Block> SAFE = safe("safe", UNCOMMON, 27);
    public static final RegistryObject<Block> MEGASAFE = safe("megasafe", RARE, 54);
    public static final RegistryObject<Block> ULTRASAFE = safe("ultrasafe", EPIC, 84);
    public static final RegistryObject<Block> EXPEDITION_GATE = shown("expedition_gate", RARE, () -> new ExpeditionGateBlock(solid(SoundType.LODESTONE, 5, 1200).noOcclusion().lightLevel(state -> 9)), "dungeon_hub", "dungeon_hub_nimbria", 0.8F);
    /** The chests and the doors of the dungeons: only found there. */
    public static final RegistryObject<Block> DUNGEON_CHEST = shown("dungeon_chest", RARE, () -> new DungeonChestBlock(solid(SoundType.WOOD, -1, 3600000).noOcclusion()), "dungeon_chest", "dungeon_chest_nimbria", 0.75F);
    public static final RegistryObject<Block> DUNGEON_BARS = register("dungeon_bars", COMMON, () -> new DungeonBarsBlock(solid(SoundType.CHAIN, 5, 1200).noOcclusion()));
    public static final RegistryObject<Block> AMETHYST_PORTAL_BLOCK = block("amethyst_portal_block", COMMON, SoundType.METAL, 5, 1200);
    public static final RegistryObject<Block> TITANE_PORTAL_BLOCK = block("titane_portal_block", COMMON, SoundType.METAL, 5, 1200);
    public static final RegistryObject<Block> PALADIUM_PORTAL_BLOCK = block("paladium_portal_block", UNCOMMON, SoundType.METAL, 5, 1200);
    public static final RegistryObject<Block> ENDIUM_PORTAL_BLOCK = block("endium_portal_block", RARE, SoundType.METAL, 5, 1200);
    public static final RegistryObject<Block> ENDIUM_PORTAL_ANGLE = block("endium_portal_angle", RARE, SoundType.METAL, 5, 1200);
    public static final RegistryObject<Block> ENDIUM_PORTAL_HEART = block("endium_portal_heart", EPIC, SoundType.METAL, 5, 1200);
    public static final RegistryObject<Block> METAL_PORTAL = BLOCKS.register("metal_portal", () -> new MetalPortalBlock(Properties.of().noCollission().strength(-1, 3600000).lightLevel(state -> 11).sound(SoundType.GLASS).noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> PALADIUM_HOPPER = register("paladium_hopper", UNCOMMON, () -> new FastHopperBlock(solid(SoundType.METAL, 3, 8).noOcclusion()));
    public static final RegistryObject<Block> REDSTONE_OBSIDIAN = obsidian("redstone_obsidian", COMMON, 50, 1200, RedstoneObsidianBlock::new);
    public static final RegistryObject<Block> UNSTABLE_ORE = register("unstable_ore", RARE, () -> new UnstableOreBlock(solid(SoundType.DEEPSLATE, 4, 6)));
    public static final RegistryObject<Block> DEEPSLATE_FINDIUM_ORE = ore("deepslate_findium_ore", UNCOMMON, SoundType.DEEPSLATE, 7, 15, 1, 3);

    /** No item: an event sets it, and takes it back. */
    public static final RegistryObject<Block> EVENT_BLOCK = BLOCKS.register("event_block", () -> new EventBlock(Properties.of().strength(-1, 3600000).noOcclusion().noLootTable().sound(SoundType.METAL).lightLevel(state -> state.getValue(EventBlock.KIND) == EventKind.METEOR ? 12 : 7).pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> CAULDRON_CORE = register("cauldron_core", RARE, () -> new CauldronBlock(solid(SoundType.METAL, 4, 8).lightLevel(state -> 6)));
    public static final RegistryObject<Block> EXTRACTOR = BLOCKS.register("extractor", () -> new ExtractorBlock(solid(SoundType.METAL, 2, 3).noOcclusion().noLootTable()));
    /** A log under a tap. It has no item: broken, it is dead wood. */
    public static final RegistryObject<Block> TAPPED_LOG = BLOCKS.register("tapped_log", () -> new TappedLogBlock(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2, 3).ignitedByLava()));
    public static final RegistryObject<Block> GLUE = BLOCKS.register("glue", () -> new GlueBlock(Properties.of().sound(SoundType.HONEY_BLOCK).strength(0.2F).noOcclusion().noCollission().randomTicks().noLootTable().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> CAULDRON_CASING = register("cauldron_casing", UNCOMMON, () -> new Block(solid(SoundType.METAL, 4, 8)));
    public static final RegistryObject<Block> MINING_GATE = register("mining_gate", RARE, () -> new GateBlock(solid(SoundType.DEEPSLATE_TILES, 5, 1200).lightLevel(state -> 9), () -> MiningWorld.GATE, ParticleTypes.PORTAL));
    public static final RegistryObject<Block> ELEVATOR = register("elevator", UNCOMMON, () -> new ElevatorBlock(solid(SoundType.METAL, 3, 8)));
    public static final RegistryObject<Block> FERTILE_SOIL = register("fertile_soil", COMMON, () -> new FertileSoilBlock(Properties.of().mapColor(MapColor.DIRT).sound(SoundType.GRAVEL).strength(0.6F).randomTicks().isViewBlocking((state, level, pos) -> true).isSuffocating((state, level, pos) -> true)));
    public static final RegistryObject<Block> COMPRESSED_QUARTZ = block("compressed_quartz", COMMON, SoundType.STONE, 1.5F, 6);
    public static final RegistryObject<Block> EMPOWERED_QUARTZ = block("empowered_quartz", UNCOMMON, SoundType.STONE, 2, 6);
    public static final RegistryObject<Block> WITHER_RECEPTACLE = shown("wither_receptacle", RARE, () -> new WitherReceptacleBlock(solid(SoundType.STONE, 20, 1).noOcclusion()), "block/wither_receptacle_off", "block/wither_receptacle", 1);
    /** The two camps of the alignment: nobody breaks a nexus. */
    public static final RegistryObject<Block> ORDER_NEXUS = shown("order_nexus", EPIC, () -> new CampPropBlock(solid(SoundType.AMETHYST, -1, 3600000).noOcclusion().lightLevel(state -> 15), "camp/order_nexus", CampPropBlock.Form.BLOCK), "camp/order_nexus", "camp/order_nexus", 0.17F);
    public static final RegistryObject<Block> CHAOS_NEXUS = shown("chaos_nexus", EPIC, () -> new CampPropBlock(solid(SoundType.NETHERITE_BLOCK, -1, 3600000).noOcclusion().lightLevel(state -> 15), "camp/chaos_nexus", CampPropBlock.Form.BLOCK), "camp/chaos_nexus", "camp/chaos_nexus", 0.17F);
    public static final RegistryObject<Block> ORDER_BANNER = campBanner("order_banner", 0.35F, 0.675F);
    public static final RegistryObject<Block> CHAOS_BANNER = campBanner("chaos_banner", 0.35F, 0.675F);
    public static final RegistryObject<Block> ORDER_SMALL_BANNER = campBanner("order_small_banner", 0.5F, 0.5F);
    public static final RegistryObject<Block> CHAOS_SMALL_BANNER = campBanner("chaos_small_banner", 0.5F, 0.5F);
    public static final RegistryObject<Block> ORDER_FOUNTAIN = shown("order_fountain", RARE, () -> campProp("order_fountain", SoundType.STONE, CampPropBlock.Form.BLOCK, 7), "camp/order_fountain", "camp/order_fountain", 0.25F);
    public static final RegistryObject<Block> CHAOS_GENERATOR = shown("chaos_generator", RARE, () -> campProp("chaos_generator", SoundType.METAL, CampPropBlock.Form.LOW, 4), "camp/chaos_generator", "camp/chaos_generator", 1);
    public static final RegistryObject<Block> CHAOS_TUBES = shown("chaos_tubes", RARE, () -> campProp("chaos_tubes", SoundType.GLASS, CampPropBlock.Form.LOW, 11), "camp/chaos_tubes", "camp/chaos_tubes", 1);
    /** The stable of the mounts. */
    public static final RegistryObject<Block> BARN_MANAGER = shown("barn_manager", RARE, () -> new BarnBlock(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(4, 8).noOcclusion()), "mount/barn_manager", "mount/barn_manager", 1);
    public static final RegistryObject<Block> BARN_FENCE = register("barn_fence", UNCOMMON, () -> new FenceBlock(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(3, 8)));
    public static final RegistryObject<Block> BARN_FOUNDATION = register("barn_foundation", UNCOMMON, () -> new Block(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(3, 8)));
    public static final RegistryObject<Block> BARN_INCUBATOR = register("barn_incubator", RARE, () -> new Block(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(3, 8).lightLevel(state -> 7)));
    /** The caves of Fallendor: what a geode drops is an item of the same name, which puts it back. */
    public static final RegistryObject<Block> COMMON_GEODE = BLOCKS.register("common_geode", () -> new GeodeBlock(solid(SoundType.TUFF, 3, 5).noOcclusion()));
    public static final RegistryObject<Block> RARE_GEODE = BLOCKS.register("rare_geode", () -> new GeodeBlock(solid(SoundType.TUFF, 3, 5).noOcclusion()));
    public static final RegistryObject<Block> EPIC_GEODE = BLOCKS.register("epic_geode", () -> new GeodeBlock(solid(SoundType.TUFF, 3, 5).noOcclusion()));
    public static final RegistryObject<Block> LEGENDARY_GEODE = BLOCKS.register("legendary_geode", () -> new GeodeBlock(solid(SoundType.TUFF, 3, 5).noOcclusion()));
    public static final RegistryObject<Block> GEODE_CRACKER = shown("geode_cracker", UNCOMMON, () -> new GeodeMachineBlock(solid(SoundType.METAL, 3.5F, 6).noOcclusion(), GeodeCrackerEntity::new), "cave/geode_cracker", "cave/geode_cracker", 0.45F);
    public static final RegistryObject<Block> GEODE_CRUSHER = shown("geode_crusher", RARE, () -> new GeodeMachineBlock(solid(SoundType.METAL, 3.5F, 6).noOcclusion(), GeodeCrusherEntity::new), "cave/geode_crusher", "cave/geode_crusher", 0.45F);
    public static final RegistryObject<Block> CAVE_CHEST = shown("cave_chest", RARE, () -> new CaveChestBlock(solid(SoundType.WOOD, 2.5F, 6).noOcclusion()), "cave/chest", "cave/chest", 0.9F);
    public static final RegistryObject<Block> HOME_FINDER = register("home_finder", RARE, () -> new HomeFinderBlock(solid(SoundType.STONE, 4, 10).lightLevel(state -> state.getValue(HomeFinderBlock.MODE) == HomeFinderBlock.Mode.OFF ? 0 : 7)));
    public static final RegistryObject<Block> AMETHYST_ANVIL = anvil("amethyst_anvil", COMMON, 75, 60);
    public static final RegistryObject<Block> TITANE_ANVIL = anvil("titane_anvil", UNCOMMON, 50, 120);
    public static final RegistryObject<Block> PALADIUM_ANVIL = anvil("paladium_anvil", RARE, 25, 0);

    /** Each plant, and the pot that holds it. */
    public static final Map<RegistryObject<Block>, RegistryObject<Block>> POTTED = pots(ABSINTHE, HARPAGOPHYTUM, ACTAEAPACHYPODA, CLATHRUSARCHERI, HUNTER_FLOWER, MINT_FLOWER, ORTIE, SAUGE, MINERAL_FLOWER, LUCKY_FLOWER, PALADIUM_FLOWER, ENDIUM_FLOWER, CLOVER, OSTRYA_SAPLING, MAPLE_SAPLING, JACARANDA_SAPLING, JUDEECERCIS_SAPLING, WATER_BIRCH_SAPLING);

    // --- Fluids --------------------------------------------------------------------------------------------------------
    public static final RegistryObject<Block> ANGELIC_WATER = BLOCKS.register("angelic_water", () -> new LiquidBlock(ModFluids.ANGELIC_WATER, liquid()));
    public static final RegistryObject<Block> SULFURIC_WATER = BLOCKS.register("sulfuric_water", () -> new LiquidBlock(ModFluids.SULFURIC_WATER, liquid()));

    private ModBlocks() {}

    /** Registers a block and its item. */
    public static RegistryObject<Block> register(String id, Rarity rarity, Supplier<? extends Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        BLOCK_ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties().rarity(rarity)));
        return block;
    }

    /** Drawn by its block entity, and by the same model in the inventory. */
    private static RegistryObject<Block> campBanner(String id, float scale, float lift) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> campProp(id, SoundType.WOOL, CampPropBlock.Form.BANNER, 0));
        BLOCK_ITEMS.register(id, () -> new ShownItem(block.get(), new Item.Properties().rarity(UNCOMMON), "camp/" + id, "camp/" + id, scale, lift));
        return block;
    }

    private static Block campProp(String id, SoundType sound, CampPropBlock.Form form, int light) {
        return new CampPropBlock(solid(sound, 1.5F, 6).noOcclusion().lightLevel(state -> light), "camp/" + id, form);
    }

    private static RegistryObject<Block> shown(String id, Rarity rarity, Supplier<? extends Block> factory, String model, String texture, float scale) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        BLOCK_ITEMS.register(id, () -> new ShownItem(block.get(), new Item.Properties().rarity(rarity), model, texture, scale));
        return block;
    }

    @SafeVarargs
    private static Map<RegistryObject<Block>, RegistryObject<Block>> pots(RegistryObject<Block>... plants) {
        Map<RegistryObject<Block>, RegistryObject<Block>> pots = new LinkedHashMap<>();
        for (RegistryObject<Block> plant : plants) {
            pots.put(plant, BLOCKS.register("potted_" + plant.getId().getPath(), () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, plant, Properties.copy(Blocks.FLOWER_POT))));
        }
        return pots;
    }

    private static RegistryObject<Block> sapling(String id, String tree, boolean shiny) {
        return register(id, UNCOMMON, () -> new ModSaplingBlock(new WoodTreeGrower(tree, shiny), plant(SoundType.GRASS).randomTicks()));
    }

    private static RegistryObject<Block> anvil(String id, Rarity rarity, int keptCost, int uses) {
        return register(id, rarity, () -> new MetalAnvilBlock(solid(SoundType.ANVIL, 5, uses == 0 ? 3600000 : 1200), keptCost, uses));
    }

    private static RegistryObject<Block> safe(String id, Rarity rarity, int slots) {
        return register(id, rarity, () -> new SafeBlock(solid(SoundType.NETHERITE_BLOCK, 20, 3600000), slots));
    }

    private static RegistryObject<Block> chest(String id, Rarity rarity, int slots, float resistance) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new MetalChestBlock(solid(SoundType.METAL, 4, resistance).noOcclusion(), slots));
        BLOCK_ITEMS.register(id, () -> new MetalChestItem((MetalChestBlock) block.get(), new Item.Properties().rarity(rarity)));
        return block;
    }

    /** Only drops with the right tool. The tool and its level come from the tags. */
    private static RegistryObject<Block> block(String id, Rarity rarity, SoundType sound, float hardness, float resistance) {
        return register(id, rarity, () -> new Block(solid(sound, hardness, resistance)));
    }

    /** Drops whatever the tool. */
    private static RegistryObject<Block> handBlock(String id, Rarity rarity, SoundType sound, float hardness, float resistance) {
        return register(id, rarity, () -> new Block(Properties.of().sound(sound).strength(hardness, resistance)));
    }

    private static RegistryObject<Block> ore(String id, Rarity rarity, SoundType sound, float hardness, float resistance, int minXp, int maxXp) {
        return register(id, rarity, () -> new OreBlock(solid(sound, hardness, resistance), minXp, maxXp));
    }

    private static RegistryObject<Block> obsidian(String id, Rarity rarity) {
        return obsidian(id, rarity, 50, 1200);
    }

    private static RegistryObject<Block> obsidian(String id, Rarity rarity, float hardness, float resistance) {
        return block(id, rarity, SoundType.STONE, hardness, resistance);
    }

    /** Obsidian with a behaviour of its own. */
    private static RegistryObject<Block> obsidian(String id, Rarity rarity, float hardness, float resistance, Function<Properties, Block> factory) {
        return register(id, rarity, () -> factory.apply(solid(SoundType.STONE, hardness, resistance)));
    }

    /** Delays between two spawns, in ticks: a vanilla spawner takes 200 to 800. */
    private static RegistryObject<Block> spawner(String id, Rarity rarity, int minDelay, int maxDelay) {
        return register(id, rarity, () -> new MetalSpawnerBlock(solid(SoundType.METAL, 5, 10).noOcclusion(), minDelay, maxDelay));
    }

    private static RegistryObject<Block> tank(String id, Rarity rarity, int buckets) {
        return register(id, rarity, () -> new TankBlock(solid(SoundType.METAL, 5, 6), buckets));
    }

    /** {@code badLuck} is the chance, in percent, that breaking it brings trouble instead of items. */
    private static RegistryObject<Block> luckyDrawer(String id, Rarity rarity, SoundType sound, int badLuck) {
        return register(id, rarity, () -> new LuckyDrawerBlock(solid(sound, 2, 5), id, badLuck));
    }

    /** No explosion breaks them. Those of endium have only good events. */
    private static RegistryObject<Block> fake(String id) {
        return register(id, COMMON, () -> new FakePaladiumBlock(solid(SoundType.METAL, 6, 10)));
    }

    private static RegistryObject<Block> lucky(String id, Rarity rarity, SoundType sound, LuckyPool pool) {
        return register(id, rarity, () -> new LuckyBlock(solid(sound, 2, 1200), id, pool, id.startsWith("endium")));
    }

    private static RegistryObject<Block> tnt(String id, Rarity rarity, SoundType sound, float hardness, float resistance, ModTntBlock.Kind kind) {
        return register(id, rarity, () -> new ModTntBlock(Properties.of().sound(sound).strength(hardness, resistance), kind));
    }

    private static RegistryObject<Block> seeThrough(String id, Rarity rarity, float hardness, float resistance) {
        return register(id, rarity, () -> new SeeThroughBlock(solid(SoundType.METAL, hardness, resistance)));
    }

    private static RegistryObject<Block> flower(String id, Rarity rarity, Supplier<MobEffect> stewEffect, int stewTicks) {
        return register(id, rarity, () -> new ModFlowerBlock(stewEffect, stewTicks,
                plant(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ)));
    }

    /** Planted with its seeds: it has no item of its own. */
    private static RegistryObject<Block> crop(String id, Supplier<Item> seeds) {
        return BLOCKS.register(id, () -> new ModCropBlock(plant(SoundType.CROP).randomTicks(), seeds));
    }

    private static RegistryObject<Block> spike(String id, Rarity rarity, float damage) {
        return register(id, rarity, () -> new SpikeBlock(solid(SoundType.METAL, 3, 6).noOcclusion(), damage));
    }

    private static Properties solid(SoundType sound, float hardness, float resistance) {
        return Properties.of().sound(sound).strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    private static Properties metal(float hardness) {
        return solid(SoundType.METAL, hardness, 30.0F);
    }

    private static Properties plant(SoundType sound) {
        return Properties.of().mapColor(MapColor.PLANT).sound(sound).instabreak().noCollission().pushReaction(PushReaction.DESTROY);
    }

    private static Properties liquid() {
        return Properties.of().mapColor(MapColor.WATER).strength(100.0F).noCollission().noLootTable().liquid()
                .pushReaction(PushReaction.DESTROY).sound(SoundType.EMPTY).replaceable();
    }
}
