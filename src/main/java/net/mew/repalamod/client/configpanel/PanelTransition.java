package net.mew.repalamod.client.configpanel;

import net.minecraft.util.Mth;

/**
 * Opening of the config panel. The button first travels from the top right corner to the middle of the screen, then the
 * shadow comes in from the left; once over the button, it carries it to the right edge. Closing plays the same backwards.
 */
final class PanelTransition {
    static final int BUTTON_W = 22, BUTTON_H = 50, BUTTON_TOP = 32, SHADOW = 48;
    private static final long DURATION = 950L;
    private static final float TRAVEL = 0.42F;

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

    private static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** How far the shadow has come, in pixels from the left of the screen. */
    int edge(int screenW) {
        float t = Mth.clamp((progress - TRAVEL) / (1.0F - TRAVEL), 0.0F, 1.0F);
        return t <= 0.0F ? 0 : Math.round(ease(t) * (screenW + SHADOW)) - (t < 1.0F ? 0 : SHADOW);
    }

    int buttonX(int screenW) {
        int corner = screenW - BUTTON_W, middle = corner / 2;
        int travelled = Math.round(Mth.lerp(ease(Math.min(1.0F, progress / TRAVEL)), corner, middle));
        return Mth.clamp(edge(screenW) - BUTTON_W, travelled, corner);
    }

    int buttonY(int screenH) {
        return Math.round(Mth.lerp(ease(Math.min(1.0F, progress / TRAVEL)), BUTTON_TOP, (screenH - BUTTON_H) / 2.0F));
    }
}
