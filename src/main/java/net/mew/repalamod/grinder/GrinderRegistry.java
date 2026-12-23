package net.mew.repalamod.grinder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class GrinderRegistry {
    private static final String GRINDER_ID = "grinder_block";

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "repalamod");
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "repalamod");

    public static final RegistryObject<BlockEntityType<GrinderBlockEntity>> GRINDER_BE =
            BLOCK_ENTITIES.register("grinder", () -> {
                Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("repalamod", GRINDER_ID));
                if (block == null || block == Blocks.AIR) {
                    throw new IllegalStateException("Bloc introuvable : repalamod:" + GRINDER_ID);
                }
                return BlockEntityType.Builder.of(GrinderBlockEntity::new, block).build(null);
            });

    public static final RegistryObject<MenuType<GrinderMenu>> GRINDER_MENU =
            MENUS.register("grinder", () -> IForgeMenuType.create(GrinderMenu::fromNetwork));

    private GrinderRegistry() {}
}