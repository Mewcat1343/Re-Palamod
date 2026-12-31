package net.mew.repalamod.content.furnace;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class PalafurnaceRegistry {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "repalamod");

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "repalamod");

    public static final RegistryObject<BlockEntityType<PalafurnaceBlockEntity>> PALAFURNACE_BE =
            BLOCK_ENTITIES.register("palafurnace",
                    () -> BlockEntityType.Builder.of(PalafurnaceBlockEntity::new, ModBlocks.PALADIUM_FURNACE.get()).build(null));

    public static final RegistryObject<MenuType<PalafurnaceMenu>> PALAFURNACE_MENU =
            MENUS.register("palafurnace", () -> IForgeMenuType.create(PalafurnaceMenu::fromNetwork));
}
