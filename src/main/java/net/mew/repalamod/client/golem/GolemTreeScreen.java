package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.golem.GolemEntity;
import net.mew.repalamod.content.golem.GolemSheet;
import net.mew.repalamod.content.golem.GolemSkill;
import net.mew.repalamod.content.golem.Golems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** The skills on their slab of lava, moved with the mouse. A skill is learnt for good: it takes two clicks. */
public class GolemTreeScreen extends GolemWindow {
    private static final int H = 232, VIEW_X = 64, VIEW_Y = 50, VIEW_W = 294, VIEW_H = 158, GROUND_H = 660, NODE = 24, ICON = 13;
    private static final float SCALE = 0.85F;
    private static double scroll = 185;
    @Nullable
    private GolemSkill armed;

    public GolemTreeScreen(GolemEntity golem) {
        super(golem, "golem.repalamod.tree", H, 210);
    }

    private static int nodeX(GolemSkill skill) {
        return VIEW_X + VIEW_W / 2 + Math.round((skill.x - 300) * SCALE);
    }

    private static int nodeY(GolemSkill skill) {
        return VIEW_Y + Math.round(skill.y * SCALE) + 8 - (int) scroll;
    }

    @Nullable
    private GolemSkill at(int x, int y, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, x + VIEW_X, y + VIEW_Y, VIEW_W, VIEW_H)) return null;
        for (GolemSkill skill : GolemSkill.VALUES) if (PaladiumGui.inside(mouseX, mouseY, x + nodeX(skill) - NODE / 2, y + nodeY(skill) - NODE / 2, NODE, NODE)) return skill;
        return null;
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        GolemSheet sheet = golem.sheet();
        // the scissor counts in points of the screen, whatever the scale of the window
        var corner = g.pose().last().pose().transformPosition(new org.joml.Vector3f(x + VIEW_X, y + VIEW_Y, 0));
        var end = g.pose().last().pose().transformPosition(new org.joml.Vector3f(x + VIEW_X + VIEW_W, y + VIEW_Y + VIEW_H, 0));
        g.enableScissor((int) corner.x, (int) corner.y, (int) end.x, (int) end.y);
        GolemArt.sprite(g, "tree_ground", x + VIEW_X, y + VIEW_Y - (int) scroll, VIEW_W, GROUND_H);
        for (GolemSkill skill : GolemSkill.VALUES) if (skill.before != null) link(g, x, y, skill, sheet.has(skill) ? GolemArt.GOLD : sheet.canLearn(skill) ? 0xFFC56A1C : 0xFF2A1210);
        g.disableScissor();
    }

    /** Down from the first one, across, then down to the second. */
    private static void link(GuiGraphics g, int x, int y, GolemSkill skill, int color) {
        int fromX = x + nodeX(skill.before), fromY = y + nodeY(skill.before), toX = x + nodeX(skill), toY = y + nodeY(skill), middle = fromY + (toY > fromY ? 21 : -17);
        g.fill(fromX - 1, Math.min(fromY, middle), fromX + 1, Math.max(fromY, middle), color);
        g.fill(Math.min(fromX, toX) - 1, middle - 1, Math.max(fromX, toX) + 1, middle + 1, color);
        g.fill(toX - 1, Math.min(toY, middle), toX + 1, Math.max(toY, middle), color);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        GolemSheet sheet = golem.sheet();
        GolemSkill over = at(x, y, mouseX, mouseY);
        var corner = g.pose().last().pose().transformPosition(new org.joml.Vector3f(x + VIEW_X, y + VIEW_Y, 0));
        var end = g.pose().last().pose().transformPosition(new org.joml.Vector3f(x + VIEW_X + VIEW_W, y + VIEW_Y + VIEW_H, 0));
        g.enableScissor((int) corner.x, (int) corner.y, (int) end.x, (int) end.y);
        for (GolemSkill skill : GolemSkill.VALUES) {
            int left = x + nodeX(skill) - NODE / 2, top = y + nodeY(skill) - NODE / 2;
            boolean known = sheet.has(skill), can = sheet.canLearn(skill);
            GolemArt.sprite(g, "tree/slot" + (known || can ? "" : "_off") + (skill == over || skill == armed ? "_hover" : ""), left, top, NODE, NODE);
            float light = known ? 1 : can ? 0.75F : 0.35F;
            g.setColor(light, light, light, 1);
            GolemArt.sprite(g, "icon_" + skill.icon, left + (NODE - ICON) / 2, top + (NODE - ICON) / 2, ICON, ICON);
            g.setColor(1, 1, 1, 1);
            if (known) PaladiumGui.outline(g, left + 1, top + 1, NODE - 2, NODE - 2, GolemArt.GOLD);
        }
        g.disableScissor();
        GolemArt.sprite(g, "tree", x, y, W, H);
        title(g, x, y);
        PaladiumGui.centeredLabel(g, Component.translatable("golem.repalamod.points", sheet.points), x + 210, y + 36, GolemArt.GOLD);
        PaladiumGui.closeButton(g, x + closeX(), y + closeY(), PaladiumGui.inside(mouseX, mouseY, x + closeX(), y + closeY(), PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE));
        if (back(g, x, y, mouseX, mouseY)) g.renderTooltip(font, Component.translatable("golem.repalamod.nav.back"), mouseX, mouseY);
        if (over != null) g.renderTooltip(font, about(over), mouseX, mouseY);
    }

    private List<FormattedCharSequence> about(GolemSkill skill) {
        GolemSheet sheet = golem.sheet();
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(skill.title().copy().withStyle(ChatFormatting.GOLD).getVisualOrderText());
        lines.addAll(font.split(skill.text().copy().withStyle(ChatFormatting.GRAY), 190));
        Component state;
        if (sheet.has(skill)) state = Component.translatable("golem.repalamod.skill.known").withStyle(ChatFormatting.GREEN);
        else if (sheet.canLearn(skill)) state = Component.translatable(skill == armed ? "golem.repalamod.skill.confirm" : "golem.repalamod.skill.learn", skill.price).withStyle(ChatFormatting.YELLOW);
        else if (skill.before != null && !sheet.has(skill.before)) state = Component.translatable("golem.repalamod.skill.before", skill.before.title()).withStyle(ChatFormatting.RED);
        else if (sheet.points < skill.price) state = Component.translatable("golem.repalamod.skill.price", skill.price).withStyle(ChatFormatting.RED);
        else state = Component.translatable("golem.repalamod.skill.other").withStyle(ChatFormatting.RED);
        lines.addAll(font.split(state, 190));
        return lines;
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        GolemSkill skill = at(x, y, mouseX, mouseY);
        if (skill == null || !golem.sheet().canLearn(skill)) {
            armed = null;
            return super.press(x, y, mouseX, mouseY);
        }
        if (skill == armed) GolemArt.ask(Golems.Action.LEARN, golem.getId(), skill.ordinal(), 0);
        armed = skill == armed ? null : skill;
        return true;
    }

    private void move(double by) {
        scroll = Mth.clamp(scroll + by, 0, GROUND_H - VIEW_H);
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        move(way * 24);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        move(-dragY);
        return true;
    }
}
