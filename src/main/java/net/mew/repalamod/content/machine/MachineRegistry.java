package net.mew.repalamod.content.machine;

import net.mew.repalamod.content.alignment.CampPropBlock;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.event.EventEntity;
import net.mew.repalamod.content.alchemy.CauldronEntity;
import net.mew.repalamod.content.alchemy.ExtractorEntity;
import net.mew.repalamod.content.block.MetalSpawnerBlock;
import net.mew.repalamod.content.chest.MetalChestBlockEntity;
import net.mew.repalamod.content.chest.MetalChestMenu;
import net.mew.repalamod.content.safe.SafeBlockEntity;
import net.mew.repalamod.content.anvil.MetalAnvilBlock;
import net.mew.repalamod.content.cave.CaveChestBlock;
import net.mew.repalamod.content.cave.GeodeCrackerEntity;
import net.mew.repalamod.content.cave.GeodeCrackerMenu;
import net.mew.repalamod.content.cave.GeodeCrusherEntity;
import net.mew.repalamod.content.cave.GeodeCrusherMenu;
import net.mew.repalamod.content.corruption.PurificationEntity;
import net.mew.repalamod.content.corruption.PurificationMenu;
import net.mew.repalamod.content.expedition.DungeonChestBlock;
import net.mew.repalamod.content.expedition.ExpeditionGateBlock;
import net.mew.repalamod.content.finder.HomeFinderEntity;
import net.mew.repalamod.content.golem.FoodMachineEntity;
import net.mew.repalamod.content.golem.FoodMachineMenu;
import net.mew.repalamod.content.golem.GolemMenu;
import net.mew.repalamod.content.golem.GuardianBoxEntity;
import net.mew.repalamod.content.golem.GuardianBoxMenu;
import net.mew.repalamod.content.golem.KeeperMenu;
import net.mew.repalamod.content.golem.SoulRecipe;
import net.mew.repalamod.content.mount.BarnBlock;
import net.mew.repalamod.content.mount.MountMenu;
import net.mew.repalamod.content.totem.FertilityTotemEntity;
import net.mew.repalamod.content.wither.WitherReceptacleBlock;
import net.mew.repalamod.content.wood.ModSigns;
import net.minecraft.world.flag.FeatureFlags;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.stream.Stream;

public final class MachineRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, RepalamodMod.MODID);

    public static final RegistryObject<BlockEntityType<TankBlockEntity>> TANK = BLOCK_ENTITIES.register("tank",
            () -> BlockEntityType.Builder.of(TankBlockEntity::new, Stream.of(ModBlocks.GOLDEN_TANK, ModBlocks.AMETHYST_TANK, ModBlocks.TITANE_TANK, ModBlocks.PALADIUM_TANK)
                    .map(RegistryObject::get).toArray(Block[]::new)).build(null));
    public static final RegistryObject<BlockEntityType<CobblebreakerBlockEntity>> COBBLEBREAKER = BLOCK_ENTITIES.register("cobblebreaker",
            () -> BlockEntityType.Builder.of(CobblebreakerBlockEntity::new, ModBlocks.COBBLEBREAKER.get()).build(null));

    public static final RegistryObject<BlockEntityType<MetalSpawnerBlock.Entity>> SPAWNER = BLOCK_ENTITIES.register("metal_spawner",
            () -> BlockEntityType.Builder.of(MetalSpawnerBlock.Entity::new, ModBlocks.AMETHYST_SPAWNER.get(), ModBlocks.TITANE_SPAWNER.get(),
                    ModBlocks.PALADIUM_SPAWNER.get(), ModBlocks.ENDIUM_SPAWNER.get()).build(null));

    public static final RegistryObject<BlockEntityType<HomeFinderEntity>> HOME_FINDER = BLOCK_ENTITIES.register("home_finder",
            () -> BlockEntityType.Builder.of(HomeFinderEntity::new, ModBlocks.HOME_FINDER.get()).build(null));
    public static final RegistryObject<BlockEntityType<DrawbridgeBlockEntity>> DRAWBRIDGE = BLOCK_ENTITIES.register("drawbridge",
            () -> BlockEntityType.Builder.of(DrawbridgeBlockEntity::new, ModBlocks.DRAWBRIDGE.get()).build(null));

    public static final RegistryObject<BlockEntityType<PalamachineBlockEntity>> PALAMACHINE = BLOCK_ENTITIES.register("palamachine",
            () -> BlockEntityType.Builder.of(PalamachineBlockEntity::new, ModBlocks.PALAMACHINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<CrusherBlockEntity>> CRUSHER = BLOCK_ENTITIES.register("crusher",
            () -> BlockEntityType.Builder.of(CrusherBlockEntity::new, ModBlocks.CRUSHER.get()).build(null));

    public static final RegistryObject<BlockEntityType<GuardianBoxEntity>> GUARDIAN_BOX = BLOCK_ENTITIES.register("guardian_box",
            () -> BlockEntityType.Builder.of(GuardianBoxEntity::new, ModBlocks.GUARDIAN_BOX_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<FoodMachineEntity>> FOOD_MACHINE = BLOCK_ENTITIES.register("food_machine",
            () -> BlockEntityType.Builder.of(FoodMachineEntity::new, ModBlocks.FOOD_MACHINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<FertilityTotemEntity>> FERTILITY_TOTEM = BLOCK_ENTITIES.register("fertility_totem",
            () -> BlockEntityType.Builder.of(FertilityTotemEntity::new, ModBlocks.FERTILITY_TOTEM.get()).build(null));
    public static final RegistryObject<BlockEntityType<PurificationEntity>> PURIFICATION_TABLE = BLOCK_ENTITIES.register("purification_table",
            () -> BlockEntityType.Builder.of(PurificationEntity::new, ModBlocks.PURIFICATION_TABLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<MetalChestBlockEntity>> METAL_CHEST = BLOCK_ENTITIES.register("metal_chest",
            () -> BlockEntityType.Builder.of(MetalChestBlockEntity::new, ModBlocks.AMETHYST_CHEST.get(), ModBlocks.TITANE_CHEST.get(), ModBlocks.PALADIUM_CHEST.get(),
                    ModBlocks.GREEN_PALADIUM_CHEST.get(), ModBlocks.ENDIUM_CHEST.get()).build(null));

    public static final RegistryObject<BlockEntityType<SafeBlockEntity>> SAFE = BLOCK_ENTITIES.register("safe",
            () -> BlockEntityType.Builder.of(SafeBlockEntity::new, ModBlocks.SAFE.get(), ModBlocks.MEGASAFE.get(), ModBlocks.ULTRASAFE.get()).build(null));
    public static final RegistryObject<BlockEntityType<FastHopperBlock.Entity>> FAST_HOPPER = BLOCK_ENTITIES.register("fast_hopper",
            () -> BlockEntityType.Builder.of(FastHopperBlock.Entity::new, ModBlocks.PALADIUM_HOPPER.get()).build(null));

    public static final RegistryObject<BlockEntityType<ModSigns.Entity>> SIGN = BLOCK_ENTITIES.register("sign",
            () -> BlockEntityType.Builder.of(ModSigns.Entity::new, ModBlocks.JOINERY.stream().flatMap(wood -> Stream.of(wood.sign(), wood.wallSign())).map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<BlockEntityType<ModSigns.HangingEntity>> HANGING_SIGN = BLOCK_ENTITIES.register("hanging_sign",
            () -> BlockEntityType.Builder.of(ModSigns.HangingEntity::new, ModBlocks.JOINERY.stream().flatMap(wood -> Stream.of(wood.hangingSign(), wood.wallHangingSign())).map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<BlockEntityType<EventEntity>> EVENT = BLOCK_ENTITIES.register("event",
            () -> BlockEntityType.Builder.of(EventEntity::new, ModBlocks.EVENT_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<CauldronEntity>> CAULDRON = BLOCK_ENTITIES.register("cauldron",
            () -> BlockEntityType.Builder.of(CauldronEntity::new, ModBlocks.CAULDRON_CORE.get()).build(null));
    public static final RegistryObject<BlockEntityType<ExtractorEntity>> EXTRACTOR = BLOCK_ENTITIES.register("extractor",
            () -> BlockEntityType.Builder.of(ExtractorEntity::new, ModBlocks.EXTRACTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<ExpeditionGateBlock.Entity>> EXPEDITION_GATE = BLOCK_ENTITIES.register("expedition_gate",
            () -> BlockEntityType.Builder.of(ExpeditionGateBlock.Entity::new, ModBlocks.EXPEDITION_GATE.get()).build(null));
    public static final RegistryObject<BlockEntityType<DungeonChestBlock.Entity>> DUNGEON_CHEST = BLOCK_ENTITIES.register("dungeon_chest",
            () -> BlockEntityType.Builder.of(DungeonChestBlock.Entity::new, ModBlocks.DUNGEON_CHEST.get()).build(null));
    public static final RegistryObject<BlockEntityType<CaveChestBlock.Entity>> CAVE_CHEST = BLOCK_ENTITIES.register("cave_chest",
            () -> BlockEntityType.Builder.of(CaveChestBlock.Entity::new, ModBlocks.CAVE_CHEST.get()).build(null));
    public static final RegistryObject<BlockEntityType<GeodeCrackerEntity>> GEODE_CRACKER = BLOCK_ENTITIES.register("geode_cracker",
            () -> BlockEntityType.Builder.of(GeodeCrackerEntity::new, ModBlocks.GEODE_CRACKER.get()).build(null));
    public static final RegistryObject<BlockEntityType<GeodeCrusherEntity>> GEODE_CRUSHER = BLOCK_ENTITIES.register("geode_crusher",
            () -> BlockEntityType.Builder.of(GeodeCrusherEntity::new, ModBlocks.GEODE_CRUSHER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CampPropBlock.Entity>> CAMP_PROP = BLOCK_ENTITIES.register("camp_prop",
            () -> BlockEntityType.Builder.of(CampPropBlock.Entity::new, ModBlocks.ORDER_NEXUS.get(), ModBlocks.CHAOS_NEXUS.get(), ModBlocks.ORDER_BANNER.get(), ModBlocks.CHAOS_BANNER.get(), ModBlocks.ORDER_SMALL_BANNER.get(),
                    ModBlocks.CHAOS_SMALL_BANNER.get(), ModBlocks.ORDER_FOUNTAIN.get(), ModBlocks.CHAOS_GENERATOR.get(), ModBlocks.CHAOS_TUBES.get()).build(null));
    public static final RegistryObject<BlockEntityType<BarnBlock.Entity>> BARN = BLOCK_ENTITIES.register("barn_manager",
            () -> BlockEntityType.Builder.of(BarnBlock.Entity::new, ModBlocks.BARN_MANAGER.get()).build(null));
    public static final RegistryObject<BlockEntityType<WitherReceptacleBlock.Entity>> WITHER_RECEPTACLE = BLOCK_ENTITIES.register("wither_receptacle",
            () -> BlockEntityType.Builder.of(WitherReceptacleBlock.Entity::new, ModBlocks.WITHER_RECEPTACLE.get()).build(null));

    public static final RegistryObject<MenuType<MetalAnvilBlock.Menu>> METAL_ANVIL_MENU = MENUS.register("metal_anvil", () -> new MenuType<>(MetalAnvilBlock.Menu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<MetalChestMenu>> METAL_CHEST_MENU = MENUS.register("metal_chest", () -> IForgeMenuType.create(MetalChestMenu::fromNetwork));
    public static final RegistryObject<MenuType<CobblebreakerMenu>> COBBLEBREAKER_MENU = MENUS.register("cobblebreaker", () -> IForgeMenuType.create(CobblebreakerMenu::fromNetwork));
    public static final RegistryObject<MenuType<PalamachineMenu>> PALAMACHINE_MENU = MENUS.register("palamachine", () -> IForgeMenuType.create(PalamachineMenu::fromNetwork));
    public static final RegistryObject<MenuType<CrusherMenu>> CRUSHER_MENU = MENUS.register("crusher", () -> IForgeMenuType.create(CrusherMenu::fromNetwork));
    public static final RegistryObject<MenuType<MountMenu>> MOUNT_MENU = MENUS.register("mount", () -> IForgeMenuType.create(MountMenu::fromNetwork));
    public static final RegistryObject<MenuType<GolemMenu>> GOLEM_MENU = MENUS.register("golem", () -> IForgeMenuType.create(GolemMenu::fromNetwork));
    public static final RegistryObject<MenuType<GuardianBoxMenu>> GUARDIAN_BOX_MENU = MENUS.register("guardian_box", () -> IForgeMenuType.create(GuardianBoxMenu::fromNetwork));
    public static final RegistryObject<MenuType<FoodMachineMenu>> FOOD_MACHINE_MENU = MENUS.register("food_machine", () -> IForgeMenuType.create(FoodMachineMenu::fromNetwork));
    public static final RegistryObject<MenuType<PurificationMenu>> PURIFICATION_MENU = MENUS.register("purification_table", () -> IForgeMenuType.create(PurificationMenu::fromNetwork));
    public static final RegistryObject<MenuType<GeodeCrackerMenu>> GEODE_CRACKER_MENU = MENUS.register("geode_cracker", () -> IForgeMenuType.create(GeodeCrackerMenu::fromNetwork));
    public static final RegistryObject<MenuType<GeodeCrusherMenu>> GEODE_CRUSHER_MENU = MENUS.register("geode_crusher", () -> IForgeMenuType.create(GeodeCrusherMenu::fromNetwork));
    public static final RegistryObject<MenuType<KeeperMenu>> KEEPER_MENU = MENUS.register("guardian_keeper", () -> new MenuType<>(KeeperMenu::new, FeatureFlags.VANILLA_SET));
    public static final RegistryObject<MenuType<DrawbridgeMenu>> DRAWBRIDGE_MENU = MENUS.register("drawbridge", () -> IForgeMenuType.create(DrawbridgeMenu::fromNetwork));

    public static final RegistryObject<RecipeType<PalamachineRecipe>> PALAMACHINE_RECIPE = RECIPE_TYPES.register("palamachine", () -> RecipeType.simple(RepalamodMod.id("palamachine")));
    public static final RegistryObject<RecipeSerializer<PalamachineRecipe>> PALAMACHINE_SERIALIZER = RECIPE_SERIALIZERS.register("palamachine", PalamachineRecipe.Serializer::new);
    public static final RegistryObject<RecipeSerializer<SoulRecipe>> SOUL_RECIPE = RECIPE_SERIALIZERS.register("golem_soul", SoulRecipe.Serializer::new);

    private MachineRegistry() {}
}
