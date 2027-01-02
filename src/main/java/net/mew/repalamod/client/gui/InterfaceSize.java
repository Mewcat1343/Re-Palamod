package net.mew.repalamod.client.gui;

import com.mojang.blaze3d.platform.Window;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * How big the windows of the mod are, a choice of the player and not of the world. The large ones take almost the whole
 * screen, as on Paladium: the game shows them with another scale of interface, so that the mouse, the tooltips and the
 * lists of recipes follow.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public enum InterfaceSize {
    MEDIUM, LARGE;

    /** Part of the screen a large window takes at most: the game shows around it. */
    private static final double PART = 0.94D;
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("repalamod-interface.txt");
    private static InterfaceSize current = read();
    @Nullable
    private static Screen opening;
    private static boolean changed;

    /** A window with a size of its own. */
    public interface Sized extends MenuEffects.Window {
        int windowWidth();

        int windowHeight();
    }

    public static InterfaceSize current() {
        return current;
    }

    public static void set(InterfaceSize size) {
        current = size;
        try {
            Files.writeString(FILE, size.id());
        } catch (IOException e) {
            RepalamodMod.LOGGER.error("Could not save the size of the interfaces", e);
        }
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    private static InterfaceSize read() {
        try {
            return Files.exists(FILE) && Files.readString(FILE).trim().equals(LARGE.id()) ? LARGE : MEDIUM;
        } catch (IOException e) {
            return MEDIUM;
        }
    }

    private static double normal(Minecraft minecraft) {
        return minecraft.getWindow().calculateScale(minecraft.options.guiScale().get(), minecraft.isEnforceUnicode());
    }

    /** Whole scales keep the pixels even; a half is taken when it fills the screen much better. */
    static double scale(double normal, int screenW, int screenH, int windowW, int windowH, InterfaceSize size) {
        double most = Math.min(screenW / (windowW + 4.0D), screenH / (windowH + 4.0D));
        if (size == MEDIUM) return normal <= most ? normal : Math.max(1, Math.floor(most));
        most *= PART;
        double whole = Math.floor(most), half = Math.floor(most * 2) / 2;
        return Math.max(1, whole >= most * 0.88D ? whole : half);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onOpen(ScreenEvent.Opening event) {
        opening = event.getNewScreen();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClose(ScreenEvent.Closing event) {
        if (!(opening instanceof Sized) || opening == event.getScreen()) apply(Minecraft.getInstance(), 0);
        opening = null;
    }

    /** Also when the size of the game window changes, which puts the usual scale back. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInit(ScreenEvent.Init.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = event.getScreen();
        if (screen != opening && screen != minecraft.screen) return;
        opening = null;
        Window window = minecraft.getWindow();
        double scale = 0;
        if (screen instanceof Sized sized) scale = scale(normal(minecraft), window.getWidth(), window.getHeight(), sized.windowWidth(), sized.windowHeight(), current);
        if (!apply(minecraft, scale)) return;
        screen.width = window.getGuiScaledWidth();
        screen.height = window.getGuiScaledHeight();
    }

    /** 0 for the scale of the options. True when something changed. */
    private static boolean apply(Minecraft minecraft, double scale) {
        double normal = normal(minecraft), wanted = scale == 0 ? normal : scale;
        if (!changed && wanted == normal || minecraft.getWindow().getGuiScale() == wanted) return false;
        changed = wanted != normal;
        minecraft.getWindow().setGuiScale(wanted);
        return true;
    }
}
