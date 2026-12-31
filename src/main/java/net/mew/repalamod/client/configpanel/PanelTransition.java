package net.mew.repalamod.client.configpanel;

import net.minecraft.util.Mth;

/**
 * Opening of the config panel. The button first glides down along the right edge of the screen, to its middle, then the
 * whole panel slides in from there. Closing plays the same backwards.
 */
final class PanelTransition {
    static final int BUTTON_W = 22, BUTTON_H = 50, BUTTON_TOP = 32;
    private static final long DURATION = 900L;
    private static final float TRAVEL = 0.45F;

    private boolean open;
    private float progress;
    private long last;

    void toggle() {
        open = !open;
    }

    boolean isOpen() {
        return open && progress >= 1.0F;
    }

    boolean isClosed() {
        return !open && progress <= 0.0F;
    }

    boolean wantsOpen() {
        return open;
    }

    void advance(long now) {
        long elapsed = last == 0 ? 0 : Math.min(50L, now - last);
        last = now;
        progress = Mth.clamp(progress + (open ? elapsed : -elapsed) / (float) DURATION, 0.0F, 1.0F);
    }

    /** Quick at first, then softer and softer. */
    private static float slow(float t) {
        float left = 1.0F - t;
        return 1.0F - left * left * left;
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** The left edge of the panel: the width of the screen while it is hidden, 0 once in place. */
    float panelX(int screenW) {
        return screenW * (1.0F - slow(Mth.clamp((progress - TRAVEL) / (1.0F - TRAVEL), 0.0F, 1.0F)));
    }

    int buttonX(int screenW) {
        return screenW - BUTTON_W;
    }

    float buttonY(int screenH) {
        return Mth.lerp(smooth(Math.min(1.0F, progress / TRAVEL)), BUTTON_TOP, (screenH - BUTTON_H) / 2.0F);
    }
}
