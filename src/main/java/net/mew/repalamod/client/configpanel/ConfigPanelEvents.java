package net.mew.repalamod.client.configpanel;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.profile.Preset;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The Config Panel belongs to the creation of a world: once it exists, its settings no longer open. */
@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class ConfigPanelEvents {
    private static ConfigPanel panel;
    private static Screen owner;

    private ConfigPanelEvents() {}

    private static boolean ours(Screen screen) {
        return panel != null && screen == owner;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        Screen screen = e.getScreen();
        if (screen instanceof CreateWorldScreen) {
            if (owner != screen) {
                Profile.Draft draft = Preset.LATEST.draft();
                Profiles.setPending(draft);
                panel = new ConfigPanel(draft);
            }
        } else {
            // the windows belong to the player, not to the world
            if (!(screen instanceof OptionsScreen)) return;
            int width = Math.min(170, screen.width / 2 - 45);
            e.addListener(CycleButton.builder((InterfaceSize size) -> Component.translatable("choice.repalamod.interface." + size.id())).withValues(InterfaceSize.values()).withInitialValue(InterfaceSize.current())
                    .withTooltip(size -> Tooltip.create(Component.translatable("choice.repalamod.interface." + size.id() + ".info"))).create(6, 6, width, 20, Component.translatable("choice.repalamod.interface"), (button, size) -> InterfaceSize.set(size)));
            e.addListener(CycleButton.builder((MenuEffects effects) -> Component.translatable("choice.repalamod.effects." + effects.id())).withValues(MenuEffects.values()).withInitialValue(MenuEffects.current())
                    .withTooltip(effects -> Tooltip.create(Component.translatable("choice.repalamod.effects." + effects.id() + ".info"))).create(screen.width - 6 - width, 6, width, 20, Component.translatable("choice.repalamod.effects"), (button, effects) -> MenuEffects.set(effects)));
            return;
        }
        owner = screen;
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
