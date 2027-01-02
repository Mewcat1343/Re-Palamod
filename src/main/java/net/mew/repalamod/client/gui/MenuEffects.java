package net.mew.repalamod.client.gui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * How the windows of the mod come in: they slide up and fade in, over a game that darkens and blurs. A choice of the
 * player. The window is drawn apart while it fades, so that no screen has to know about it.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public enum MenuEffects {
    ALL, NO_BLUR, NONE;

    /** A screen that comes in that way, and calls {@link #background} instead of drawing the one of the game. */
    public interface Window {}

    private static final int IN_MS = 260, SLIDE = 22, BLUR = 3, ROUNDS = 2;
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("repalamod-menu-effects.txt");
    private static MenuEffects current = read();

    @Nullable
    private static Screen shown;
    private static long windowAt, veilAt, lastFrame;
    private static boolean veiled, apart, pushed;
    @Nullable
    private static RenderTarget layer;
    @Nullable
    private static PostChain blur;
    private static final List<PostPass> PASSES = new ArrayList<>();
    private static int blurWidth, blurHeight;
    private static boolean broken;

    public static MenuEffects current() {
        return current;
    }

    public static void set(MenuEffects effects) {
        current = effects;
        try {
            Files.writeString(FILE, effects.id());
        } catch (IOException e) {
            RepalamodMod.LOGGER.error("Could not save the effects of the menus", e);
        }
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    private static MenuEffects read() {
        try {
            String saved = Files.exists(FILE) ? Files.readString(FILE).trim() : "";
            for (MenuEffects effects : values()) if (effects.id().equals(saved)) return effects;
        } catch (IOException e) {
            RepalamodMod.LOGGER.error("Could not read the effects of the menus", e);
        }
        return ALL;
    }

    /** Fast at first, then slower and slower. */
    private static float since(long start) {
        float left = 1 - Mth.clamp((Util.getMillis() - start) / (float) IN_MS, 0, 1);
        return current == NONE ? 1 : 1 - left * left * left;
    }

    /** What the windows draw behind them. The game behind is already dark when they come in with {@link #onStart}. */
    public static void background(Screen screen, GuiGraphics g) {
        if (veiled) MinecraftForge.EVENT_BUS.post(new ScreenEvent.BackgroundRendered(screen, g));
        else screen.renderBackground(g);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onStart(ScreenEvent.Render.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = event.getScreen();
        if (!(screen instanceof Window) || screen != minecraft.screen || minecraft.level == null) return;
        long now = Util.getMillis();
        if (screen != shown) {
            // from one window to another the game stays as it is behind them
            if (now - lastFrame > 250) veilAt = now;
            windowAt = now;
            shown = screen;
        }
        lastFrame = now;
        GuiGraphics g = event.getGuiGraphics();
        float veil = since(veilAt), in = since(windowAt);
        if (current == ALL) blur(g, minecraft, veil, event.getPartialTick());
        g.fillGradient(0, 0, screen.width, screen.height, (int) (0xA0 * veil) << 24 | 0x0B0A0E, (int) (0xC4 * veil) << 24 | 0x0B0A0E);
        veiled = pushed = true;
        g.pose().pushPose();
        if (in >= 1) return;
        g.flush();
        start(minecraft.getMainRenderTarget());
        g.pose().translate(0, (1 - in) * SLIDE, 0);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEnd(ScreenEvent.Render.Post event) {
        veiled = false;
        if (!pushed) return;
        pushed = false;
        GuiGraphics g = event.getGuiGraphics();
        g.pose().popPose();
        if (apart) {
            g.flush();
            finish(g, Minecraft.getInstance(), since(windowAt));
        } else if (layer != null) {
            layer.destroyBuffers();
            layer = null;
        }
    }

    // --- The window fades ----------------------------------------------------------------------------------------------

    /** Draws from now on over a copy of the game. */
    private static void start(RenderTarget main) {
        if (layer == null || layer.width != main.width || layer.height != main.height) {
            if (layer != null) layer.destroyBuffers();
            layer = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        }
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, layer.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, 16384, 9728);
        layer.bindWrite(false);
        RenderSystem.clearDepth(1);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        apart = true;
    }

    private static void finish(GuiGraphics g, Minecraft minecraft, float alpha) {
        apart = false;
        // what is see-through in the window has left holes in the copy
        RenderSystem.colorMask(false, false, false, true);
        RenderSystem.clearColor(0, 0, 0, 1);
        RenderSystem.clear(16384, Minecraft.ON_OSX);
        RenderSystem.colorMask(true, true, true, true);
        minecraft.getMainRenderTarget().bindWrite(false);

        float w = (float) (minecraft.getWindow().getWidth() / minecraft.getWindow().getGuiScale()), h = (float) (minecraft.getWindow().getHeight() / minecraft.getWindow().getGuiScale());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, layer.getColorTextureId());
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        Matrix4f pose = g.pose().last().pose();
        BufferBuilder out = Tesselator.getInstance().getBuilder();
        out.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        out.vertex(pose, 0, h, 0).uv(0, 0).endVertex();
        out.vertex(pose, w, h, 0).uv(1, 0).endVertex();
        out.vertex(pose, w, 0, 0).uv(1, 1).endVertex();
        out.vertex(pose, 0, 0, 0).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(out.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableDepthTest();
    }

    // --- The game blurs ------------------------------------------------------------------------------------------------

    private static void blur(GuiGraphics g, Minecraft minecraft, float part, float partialTick) {
        int radius = Math.round(part * BLUR * (float) minecraft.getWindow().getGuiScale());
        if (radius < 1 || broken) return;
        RenderTarget main = minecraft.getMainRenderTarget();
        if (blur == null) {
            try {
                load(minecraft, main);
            } catch (IOException | RuntimeException e) {
                RepalamodMod.LOGGER.error("No blur behind the menus", e);
                broken = true;
                return;
            }
        }
        if (blurWidth != main.width || blurHeight != main.height) blur.resize(blurWidth = main.width, blurHeight = main.height);
        for (PostPass pass : PASSES) pass.getEffect().safeGetUniform("Radius").set((float) radius);
        g.flush();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        blur.process(partialTick);
        main.bindWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** The blur of the game itself, across then down, twice. */
    private static void load(Minecraft minecraft, RenderTarget main) throws IOException {
        blur = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), main, RepalamodMod.id("shaders/post/menu_blur.json"));
        RenderTarget swap = blur.getTempTarget("swap");
        for (int i = 0; i < ROUNDS; i++) {
            PostPass across = blur.addPass("blur", main, swap), down = blur.addPass("blur", swap, main);
            across.getEffect().safeGetUniform("BlurDir").set(1.0F, 0.0F);
            down.getEffect().safeGetUniform("BlurDir").set(0.0F, 1.0F);
            PASSES.add(across);
            PASSES.add(down);
        }
        // also gives the passes their matrix
        blur.resize(blurWidth = main.width, blurHeight = main.height);
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onReload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> {
                if (blur != null) blur.close();
                blur = null;
                broken = false;
                PASSES.clear();
            });
        }
    }
}
