package net.mew.repalamod.client.configpanel;

import com.mojang.logging.LogUtils;
import net.mew.repalamod.config.ProfileDraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class ConfigPanelEvents {
    private static final Logger LOG = LogUtils.getLogger();
    private static ConfigPanel panel;
    private static CreateWorldScreen owner;

    private ConfigPanelEvents() {}

    private static boolean ours(Screen screen) {
        return panel != null && screen == owner;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        LOG.info("[RePalamod] init sur {}", e.getScreen().getClass().getName());
        if (!(e.getScreen() instanceof CreateWorldScreen screen)) return;
        if (owner != screen) {
            owner = screen;
            ProfileDraft.pending = new ProfileDraft();
            panel = new ConfigPanel(ProfileDraft.pending);
        }
        panel.layout(screen.width, screen.height);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post e) {
        if (!ours(e.getScreen())) return;
        if (panel.needsLayout(e.getScreen().width, e.getScreen().height)) {
            panel.layout(e.getScreen().width, e.getScreen().height);
        }
        panel.render(e.getGuiGraphics(), e.getMouseX(), e.getMouseY(), e.getPartialTick());
    }

    @SubscribeEvent
    public static void onPress(ScreenEvent.MouseButtonPressed.Pre e) {
        if (ours(e.getScreen()) && panel.mouseClicked(e.getMouseX(), e.getMouseY(), e.getButton())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre e) {
        if (ours(e.getScreen()) && panel.mouseReleased(e.getMouseX(), e.getMouseY(), e.getButton())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDrag(ScreenEvent.MouseDragged.Pre e) {
        if (ours(e.getScreen())
                && panel.mouseDragged(e.getMouseX(), e.getMouseY(), e.getMouseButton(), e.getDragX(), e.getDragY())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre e) {
        if (ours(e.getScreen()) && panel.blocks(e.getMouseX(), e.getMouseY())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre e) {
        if (ours(e.getScreen()) && e.getKeyCode() == GLFW.GLFW_KEY_ESCAPE && panel.closeOnEscape()) {
            e.setCanceled(true);
        }
    }
}