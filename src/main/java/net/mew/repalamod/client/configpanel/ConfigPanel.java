package net.mew.repalamod.client.configpanel;

import com.mojang.blaze3d.systems.RenderSystem;
import net.mew.repalamod.config.ProfileDraft;
import net.mew.repalamod.config.ProfileSchema;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public final class ConfigPanel {
    private static final ResourceLocation PANEL = new ResourceLocation("repalamod", "textures/gui/config_panel.png");
    private static final ResourceLocation TAB = new ResourceLocation("repalamod", "textures/gui/config_panel_button.png");
    private static final int PANEL_W = 320, PANEL_H = 180;
    private static final int TAB_W = 13, TAB_H = 31, TAB_Y = 32;
    private static final int CLOSE_X = 12, CLOSE_Y = 78, CLOSE_W = 16, CLOSE_H = 24;

    private record Placed(AbstractWidget widget, int x, int y) {}

    private final ProfileDraft draft;
    private final List<Placed> widgets = new ArrayList<>();
    private int screenW, screenH;
    private boolean open;
    private float slide;

    public ConfigPanel(ProfileDraft draft) {
        this.draft = draft;
    }

    public void layout(int w, int h) {
        screenW = w;
        screenH = h;
        widgets.clear();
        int x = 31, y = 28, width = 150;
        add(CycleButton.<String>builder(id -> Component.translatable("era.repalamod." + id))
                .withValues(ProfileSchema.ERAS)
                .withInitialValue(draft.era)
                .create(0, 0, width, 18, Component.translatable("screen.repalamod.era"),
                        (button, id) -> draft.era = id), x, y);
        for (String module : ProfileSchema.MODULES) {
            y += 22;
            add(CycleButton.onOffBuilder(draft.modules.contains(module))
                    .create(0, 0, width, 18, Component.translatable("module.repalamod." + module),
                            (button, on) -> {
                                if (on) draft.modules.add(module);
                                else draft.modules.remove(module);
                            }), x, y);
        }
    }

    private void add(AbstractWidget widget, int x, int y) {
        widgets.add(new Placed(widget, x, y));
    }

    public boolean needsLayout(int w, int h) {
        return w != screenW || h != screenH;
    }

    private int panelX() {
        return screenW - TAB_W - Math.round(slide * (PANEL_W - TAB_W));
    }

    private int panelY() {
        return Math.max(0, (screenH - PANEL_H) / 2);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void render(GuiGraphics g, int mx, int my, float pt) {
        float target = open ? 1F : 0F;
        slide = Mth.lerp(0.3F, slide, target);
        if (Math.abs(slide - target) < 0.005F) slide = target;

        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (slide <= 0F) {
            g.blit(TAB, screenW - TAB_W, TAB_Y, 0, 0, TAB_W, TAB_H, TAB_W, TAB_H);
        } else {
            int px = panelX(), py = panelY();
            g.blit(PANEL, px, py, 0, 0, PANEL_W, PANEL_H, PANEL_W, PANEL_H);
            if (slide >= 1F) {
                for (Placed p : widgets) {
                    p.widget().setX(px + p.x());
                    p.widget().setY(py + p.y());
                    p.widget().render(g, mx, my, pt);
                }
            }
        }
        g.pose().popPose();
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (slide <= 0F) {
            if (in(mx, my, screenW - TAB_W - 2, TAB_Y - 2, TAB_W + 2, TAB_H + 4)) {
                open = true;
                return true;
            }
            return false;
        }
        int px = panelX(), py = panelY();
        if (open && slide >= 1F) {
            if (in(mx, my, px + CLOSE_X, py + CLOSE_Y, CLOSE_W, CLOSE_H)) {
                open = false;
                return true;
            }
            for (Placed p : widgets) {
                if (p.widget().mouseClicked(mx, my, button)) return true;
            }
        }
        return in(mx, my, px, py, PANEL_W, PANEL_H);
    }

    public boolean mouseReleased(double mx, double my, int button) {
        boolean handled = false;
        if (open && slide >= 1F) {
            for (Placed p : widgets) handled |= p.widget().mouseReleased(mx, my, button);
        }
        return handled;
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        boolean handled = false;
        if (open && slide >= 1F) {
            for (Placed p : widgets) handled |= p.widget().mouseDragged(mx, my, button, dx, dy);
        }
        return handled;
    }

    public boolean blocks(double mx, double my) {
        return slide > 0F && in(mx, my, panelX(), panelY(), PANEL_W, PANEL_H);
    }

    public boolean closeOnEscape() {
        if (!open) return false;
        open = false;
        return true;
    }
}