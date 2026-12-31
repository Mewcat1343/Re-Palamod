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
        int right = screen.width - 11, middle = screen.height / 2, tabs = screen.width >= 560 ? 70 : 90;
        switch (++ticks) {
            case 20 -> photo("panel-closed");
            case 21 -> click(screen, right, 50);
            case 26 -> photo("panel-move-1");
            case 30 -> photo("panel-move-2");
            case 34 -> photo("panel-move-3");
            case 37 -> photo("panel-move-4");
            case 60 -> photo("panel-simple");
            case 61 -> {
                for (int i = 0; i < 9; i++) MinecraftForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Pre(screen, 100, middle, -1));
            }
            case 65 -> photo("panel-simple-end");
            case 66 -> click(screen, 330, tabs);
            case 70 -> photo("panel-world");
            case 71 -> click(screen, 120, tabs);
            case 80 -> photo("panel-advanced");
            case 81 -> click(screen, 240, tabs);
            case 83 -> click(screen, 90, tabs + 24);
            case 90 -> photo("panel-custom");
            case 91 -> click(screen, right, middle);
            case 98 -> photo("panel-close-1");
            case 130 -> photo("panel-closed-again");
            case 140 -> screen.children().stream().filter(child -> child instanceof Button button && button.getMessage().equals(Component.translatable("selectWorld.create")))
                    .forEach(child -> ((Button) child).onPress());
            default -> {}
        }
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
