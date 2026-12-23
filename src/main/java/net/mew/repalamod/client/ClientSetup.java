package net.mew.repalamod.client;

import net.mew.repalamod.backpack.BackpackMenuTypes;
import net.mew.repalamod.client.screens.BackpackScreen;
import net.mew.repalamod.client.screens.GrinderScreen;
import net.mew.repalamod.client.screens.PalafurnaceScreen;
import net.mew.repalamod.grinder.GrinderRegistry;
import net.mew.repalamod.palafurnace.PalafurnaceRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "repalamod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(BackpackMenuTypes.BACKPACK.get(), BackpackScreen::new);
            MenuScreens.register(PalafurnaceRegistry.PALAFURNACE_MENU.get(), PalafurnaceScreen::new);
            MenuScreens.register(GrinderRegistry.GRINDER_MENU.get(), GrinderScreen::new);
        });
    }
}