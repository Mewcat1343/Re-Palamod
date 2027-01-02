package net.mew.repalamod.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Colours, frames, titles, slots and arrows shared by every screen of the mod, measured on the interface mockups. */
public final class PaladiumGui {
    public static final int BACKGROUND = 0xFF1E1D23, PANEL = 0xFF1A191E, SLOT = 0xFF161519, EDGE = 0xFF40404D, SLOT_EDGE = 0xFFB8B9C4;
    public static final int RED = 0xFFEF3926, DARK_RED = 0xFFB01F12, WHITE = 0xFFFFFFFF, MUTED = 0xFF8B8B94, DIM = 0xFF3F3F4C;
    public static final int ORANGE = 0xFFFF8A1F, GREEN = 0xFF37D45A;
    public static final int CLOSE_SIZE = 10;
    private static final Style TITLE = Style.EMPTY.withFont(RepalamodMod.id("title")), LABEL = Style.EMPTY.withFont(RepalamodMod.id("label"));
    /** Empty space the two fonts leave above their capitals. */
    private static final float TITLE_TOP = 7.5F, LABEL_TOP = 0.25F;

    private PaladiumGui() {}

    public static ResourceLocation texture(String name) {
        return RepalamodMod.id("textures/gui/" + name + ".png");
    }

    /** The dark window with cut corners and its grey border. */
    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 6, y, x + w - 6, y + h, BACKGROUND);
        g.fill(x, y + 6, x + 6, y + h - 6, BACKGROUND);
        g.fill(x + w - 6, y + 6, x + w, y + h - 6, BACKGROUND);
        g.fill(x + 9, y + 6, x + w - 9, y + 8, EDGE);
        g.fill(x + 9, y + h - 8, x + w - 9, y + h - 6, EDGE);
        g.fill(x + 7, y + 8, x + 9, y + h - 8, EDGE);
        g.fill(x + w - 9, y + 8, x + w - 7, y + h - 8, EDGE);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Red title in the font of the mockups, 15 pixels high, reduced when a language needs more than {@code maxWidth}. */
    public static void title(GuiGraphics g, Component text, float x, float y, int maxWidth) {
        title(g, text, x, y, maxWidth, RED, DARK_RED);
    }

    public static void centeredTitle(GuiGraphics g, Component text, float centerX, float y, int maxWidth, int color, int shadow) {
        title(g, text, centerX - Math.min(maxWidth, titleWidth(text)) / 2.0F, y, maxWidth, color, shadow);
    }

    public static void title(GuiGraphics g, Component text, float x, float y, int maxWidth, int color, int shadow) {
        var font = Minecraft.getInstance().font;
        Component styled = text.copy().withStyle(TITLE);
        float scale = Math.min(1.0F, maxWidth / (float) Math.max(1, font.width(styled)));
        g.pose().pushPose();
        g.pose().translate(x, y + 15.0F * (1.0F - scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(0.0F, 1.0F - TITLE_TOP, 0.0F);
        g.drawString(font, styled, 0, 0, shadow, false);
        g.pose().translate(0.0F, -1.0F, 0.0F);
        g.drawString(font, styled, 0, 0, color, false);
        g.pose().popPose();
    }

    public static int titleWidth(Component text) {
        return Minecraft.getInstance().font.width(text.copy().withStyle(TITLE));
    }

    /** Small capitals of the mockups. */
    public static void label(GuiGraphics g, Component text, float x, float y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y - LABEL_TOP, 0.0F);
        g.drawString(Minecraft.getInstance().font, text.copy().withStyle(LABEL), 0, 0, color, false);
        g.pose().popPose();
    }

    public static void centeredLabel(GuiGraphics g, Component text, float centerX, float y, int color) {
        label(g, text, centerX - labelWidth(text) / 2.0F, y, color);
    }

    public static int labelWidth(Component text) {
        return Minecraft.getInstance().font.width(text.copy().withStyle(LABEL));
    }

    /** Icon, name and line that open a part of a screen. */
    public static void section(GuiGraphics g, String icon, Component text, int x, int y, int right) {
        sprite(g, icon, x, y, 12, 11);
        label(g, text, x + 17, y + 3, WHITE);
        int line = x + 17 + labelWidth(text) + 5;
        if (line < right) g.fill(line, y + 5, right, y + 6, WHITE);
    }

    /** Case of 18 pixels: {@code x} and {@code y} are its corner, not the one of the item. */
    public static void slot(GuiGraphics g, int x, int y) {
        slot(g, x, y, SLOT_EDGE, SLOT);
    }

    public static void slot(GuiGraphics g, int x, int y, int edge, int inside) {
        g.fill(x, y, x + 18, y + 18, edge);
        g.fill(x + 1, y + 1, x + 17, y + 17, inside);
    }

    public static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(texture(name), x, y, w, h, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    /** A white sprite in the given colour. */
    public static void tinted(GuiGraphics g, String name, int x, int y, int w, int h, int color) {
        g.setColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        sprite(g, name, x, y, w, h);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The lower part of a white sprite, in the given colour. */
    public static void tintedUp(GuiGraphics g, String name, int x, int y, int w, int h, float part, int color) {
        g.setColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        clipped(g, name, x, y, w, h, x, y + h - Math.round(h * Mth.clamp(part, 0.0F, 1.0F)), x + w, y + h);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** A white ring, in the given colour: the {@code part} of it that a hand going round from noon has passed. {@code middle} is the height of its centre, from 0 to 1. */
    public static void round(GuiGraphics g, String name, float x, float y, float w, float h, float middle, float part, int color) {
        if (part <= 0) return;
        int steps = Math.max(1, Math.round(72 * Mth.clamp(part, 0, 1)));
        float centerX = x + w / 2, centerY = y + h * middle;
        var pose = g.pose().last().pose();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture(name));
        RenderSystem.setShaderColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var out = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        out.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX);
        float beforeX = 0, beforeY = 0;
        for (int i = 0; i <= steps; i++) {
            double angle = Math.PI * 2 * Math.min(part, 1) * i / steps, alongX = Math.sin(angle), alongY = -Math.cos(angle);
            // as far as the edge of the picture
            double far = Math.min(alongX == 0 ? 1e6 : w / 2 / Math.abs(alongX), alongY < 0 ? h * middle / -alongY : alongY > 0 ? h * (1 - middle) / alongY : 1e6);
            float atX = (float) (centerX + alongX * far), atY = (float) (centerY + alongY * far);
            if (i > 0) {
                out.vertex(pose, centerX, centerY, 0).uv(0.5F, middle).endVertex();
                out.vertex(pose, atX, atY, 0).uv((atX - x) / w, (atY - y) / h).endVertex();
                out.vertex(pose, beforeX, beforeY, 0).uv((beforeX - x) / w, (beforeY - y) / h).endVertex();
            }
            beforeX = atX;
            beforeY = atY;
        }
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(out.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The sprite {@code name_empty}, covered from the left by {@code name} as the work goes on. */
    public static void progressRight(GuiGraphics g, String name, int x, int y, int w, int h, float progress) {
        sprite(g, name + "_empty", x, y, w, h);
        clipped(g, name, x, y, w, h, x, y, x + Math.round(w * Mth.clamp(progress, 0.0F, 1.0F)), y + h);
    }

    public static void progressDown(GuiGraphics g, String name, int x, int y, int w, int h, float progress) {
        sprite(g, name + "_empty", x, y, w, h);
        clipped(g, name, x, y, w, h, x, y, x + w, y + Math.round(h * Mth.clamp(progress, 0.0F, 1.0F)));
    }

    /** Fills from the bottom, for flames and heat. */
    public static void levelUp(GuiGraphics g, String name, int x, int y, int w, int h, float level, int color) {
        sprite(g, name + "_empty", x, y, w, h);
        RenderSystem.setShaderColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        clipped(g, name, x, y, w, h, x, y + h - Math.round(h * Mth.clamp(level, 0.0F, 1.0F)), x + w, y + h);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void clipped(GuiGraphics g, String name, int x, int y, int w, int h, int left, int top, int right, int bottom) {
        if (right <= left || bottom <= top) return;
        RenderSystem.enableBlend();
        int width = right - left, height = bottom - top;
        g.blit(texture(name), left, top, width, height, left - x, top - y, width, height, w, h);
    }

    public static void closeButton(GuiGraphics g, int x, int y, boolean hovered) {
        sprite(g, hovered ? "close_hover" : "close", x, y, CLOSE_SIZE, CLOSE_SIZE);
    }

    /** Keeps what follows in a rectangle, until {@code disableScissor}. It follows the window: its scale and its slide. */
    public static void clip(GuiGraphics g, float x, float y, float w, float h) {
        var pose = g.pose().last().pose();
        var corner = pose.transformPosition(new org.joml.Vector3f(x, y, 0));
        var end = pose.transformPosition(new org.joml.Vector3f(x + w, y + h, 0));
        g.enableScissor(Math.round(corner.x), Math.round(corner.y), Math.round(end.x), Math.round(end.y));
    }

    public static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }
}
