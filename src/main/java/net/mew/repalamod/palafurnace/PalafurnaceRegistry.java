package net.mew.repalamod.palafurnace;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class PalafurnaceRegistry {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "repalamod");

    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "repalamod");

    public static final RegistryObject<BlockEntityType<PalafurnaceBlockEntity>> PALAFURNACE_BE =
            BLOCK_ENTITY_TYPES.register("palafurnace", () -> {
                Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("repalamod", "paladium_furnace"));
                if (block == null || block == Blocks.AIR) {
                    throw new IllegalStateException("Bloc introuvable : repalamod:paladium_furnace");
                }
                return BlockEntityType.Builder.of(PalafurnaceBlockEntity::new, block).build(null);
            });

    public static final RegistryObject<MenuType<PalafurnaceMenu>> PALAFURNACE_MENU =
            MENU_TYPES.register("palafurnace", () -> IForgeMenuType.create(PalafurnaceMenu::fromNetwork));
}