package net.mew.repalamod.content.grinder;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class GrinderRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, RepalamodMod.MODID);

    public static final RegistryObject<BlockEntityType<GrinderBlockEntity>> GRINDER_BE = BLOCK_ENTITIES.register("grinder",
            () -> BlockEntityType.Builder.of(GrinderBlockEntity::new, ModBlocks.GRINDER_BLOCK.get()).build(null));
    public static final RegistryObject<MenuType<GrinderMenu>> GRINDER_MENU = MENUS.register("grinder", () -> IForgeMenuType.create(GrinderMenu::fromNetwork));

    public static final RegistryObject<RecipeType<GrindingRecipe>> GRINDING = RECIPE_TYPES.register("grinding", () -> RecipeType.simple(RepalamodMod.id("grinding")));
    public static final RegistryObject<RecipeType<GrinderAssemblyRecipe>> ASSEMBLY = RECIPE_TYPES.register("grinder_assembly", () -> RecipeType.simple(RepalamodMod.id("grinder_assembly")));
    public static final RegistryObject<RecipeSerializer<GrindingRecipe>> GRINDING_SERIALIZER = RECIPE_SERIALIZERS.register("grinding", GrindingRecipe.Serializer::new);
    public static final RegistryObject<RecipeSerializer<GrinderAssemblyRecipe>> ASSEMBLY_SERIALIZER = RECIPE_SERIALIZERS.register("grinder_assembly", GrinderAssemblyRecipe.Serializer::new);

    private GrinderRegistry() {}
}
