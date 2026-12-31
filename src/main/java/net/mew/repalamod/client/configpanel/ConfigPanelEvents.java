package net.mew.repalamod.client.configpanel;

import net.mew.repalamod.profile.Preset;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class ConfigPanelEvents {
    private static ConfigPanel panel;
    private static CreateWorldScreen owner;

    private ConfigPanelEvents() {}

    private static boolean ours(Screen screen) {
        return panel != null && screen == owner;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof CreateWorldScreen screen)) return;
        if (owner != screen) {
            owner = screen;
            Profile.Draft draft = Preset.CLASSIC.draft();
            Profiles.setPending(draft);
            panel = new ConfigPanel(draft);
        }
        panel.layout(screen.width, screen.height);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post e) {
        if (ours(e.getScreen())) panel.render(e.getGuiGraphics(), e.getMouseX(), e.getMouseY());
    }

    @SubscribeEvent
    public static void onPress(ScreenEvent.MouseButtonPressed.Pre e) {
        if (ours(e.getScreen()) && panel.mouseClicked(e.getMouseX(), e.getMouseY(), e.getButton())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre e) {
        if (ours(e.getScreen()) && panel.mouseReleased()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDrag(ScreenEvent.MouseDragged.Pre e) {
        if (ours(e.getScreen()) && panel.mouseDragged(e.getMouseX(), e.getMouseY())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre e) {
        if (ours(e.getScreen()) && panel.scroll(e.getScrollDelta())) e.setCanceled(true);
    }

    /** Nothing reaches the screen under the panel: the name of the world must not change while it is hidden. */
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre e) {
        if (!ours(e.getScreen())) return;
        if (e.getKeyCode() == GLFW.GLFW_KEY_ESCAPE ? panel.closeOnEscape() : panel.covers()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onType(ScreenEvent.CharacterTyped.Pre e) {
        if (ours(e.getScreen()) && panel.covers()) e.setCanceled(true);
    }
}
