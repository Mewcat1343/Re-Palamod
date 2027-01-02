package net.mew.repalamod.client.hub;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.hub.Hub;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Hands the answers of the server to the pages of the menu. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HubClient {
    private HubClient() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        Hub.onShop = ShopScreen::receive;
        Hub.onMarket = MarketScreen::receive;
        Hub.onClicker = ClickerScreen::receive;
        Hub.onQuests = QuestScreen::receive;
        Hub.onPass = PassScreen::receive;
        Hub.onRanking = RankingScreen::receive;
        Hub.onTrixium = TrixiumScreen::receive;
        Hub.onAlignment = AlignmentScreen::receive;
        Hub.open = page -> net.minecraft.client.Minecraft.getInstance().setScreen(HubScreen.of(page));
        Hub.onFaction = FactionScreen::receive;
    }
}
