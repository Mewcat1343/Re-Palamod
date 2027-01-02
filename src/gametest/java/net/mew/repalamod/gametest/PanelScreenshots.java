package net.mew.repalamod.gametest;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * With "-Drepalamod.panelScreenshots=true", photographs the config panel while it opens and in both modes, then creates a
 * world with the changed settings, logs its profile and closes the game.
 */
@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class PanelScreenshots {
    private static final boolean ACTIVE = Boolean.getBoolean("repalamod.panelScreenshots");
    private static int ticks, played;

    private PanelScreenshots() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (!ACTIVE || event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null) return;
        if (minecraft.screen instanceof TitleScreen && ticks == 0) CreateWorldScreen.openFresh(minecraft, minecraft.screen);
        if (minecraft.player != null && ++played == 40) {
            RepalamodMod.LOGGER.info("PANEL WORLD {}", Profiles.server().toJson().replaceAll("\\s+", ""));
            minecraft.stop();
        }
        if (!(minecraft.screen instanceof CreateWorldScreen screen)) return;
        int right = screen.width - 11, middle = screen.height / 2;
        switch (++ticks) {
            case 20 -> photo("panel-closed");
            case 21 -> click(screen, right, 50);
            case 26 -> photo("panel-move-1");
            case 30 -> photo("panel-move-2");
            case 34 -> photo("panel-move-3");
            case 37 -> photo("panel-move-4");
            case 60 -> photo("panel-top");
            case 61 -> click(screen, 190, 82); // V9
            case 65 -> photo("panel-version");
            case 66 -> scroll(screen, 9);
            case 74 -> photo("panel-middle");
            case 75 -> scroll(screen, 200);
            case 84 -> click(screen, 95, screen.height - 43);
            case 85 -> photo("panel-switch");
            case 92 -> photo("panel-advanced");
            case 93 -> click(screen, 160, middle);
            case 94 -> scroll(screen, 200);
            case 104 -> photo("panel-end");
            case 111 -> click(screen, right, middle);
            case 118 -> photo("panel-close-1");
            case 150 -> photo("panel-closed-again");
            case 160 -> screen.children().stream().filter(child -> child instanceof Button button && button.getMessage().equals(Component.translatable("selectWorld.create")))
                    .forEach(child -> ((Button) child).onPress());
            default -> {}
        }
    }

    private static void scroll(Screen screen, int times) {
        for (int i = 0; i < times; i++) MinecraftForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Pre(screen, 100, screen.height / 2.0, -1));
    }

    private static void click(Screen screen, double x, double y) {
        MinecraftForge.EVENT_BUS.post(new ScreenEvent.MouseButtonPressed.Pre(screen, x, y, 0));
        MinecraftForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen, x, y, 0));
    }

    private static void photo(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), message -> {});
    }
}
