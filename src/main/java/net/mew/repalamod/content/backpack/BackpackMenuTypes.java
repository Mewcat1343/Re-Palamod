package net.mew.repalamod.content.backpack;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class BackpackMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "repalamod");
    public static final RegistryObject<MenuType<BackpackMenus>> BACKPACK =
            MENUS.register("backpack", () -> IForgeMenuType.create(BackpackMenus::fromNetwork));

    private BackpackMenuTypes() {}
}
