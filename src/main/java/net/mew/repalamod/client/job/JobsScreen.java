package net.mew.repalamod.client.job;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.client.hub.QuestScreen;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** The four jobs side by side with the quests of the day under them; a click opens the page of one job. */
public class JobsScreen extends HubScreen {
    private static final int CARD_W = 73, CARD_X = 19, CARD_Y = 36, CARD_H = 98, QUEST_Y = 150, QUEST_W = 95, QUEST_H = 46;
    @Nullable
    private Job chosen;

    public JobsScreen() {
        super(Page.JOBS);
    }

    @Override
    protected void init() {
        if (Profiles.current().is(Toggle.QUESTS)) QuestScreen.refresh();
    }

    private static int card(int x, Job job) {
        return x + CARD_X + job.ordinal() * CARD_W;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        if (chosen != null) {
            page(g, chosen, x, y, mouseX, mouseY);
            return;
        }
        for (Job job : Job.values()) {
            int left = card(x, job), middle = left + CARD_W / 2, level = Job.levelOf(JobsClient.experience(job));
            boolean over = PaladiumGui.inside(mouseX, mouseY, left, y + CARD_Y, CARD_W, CARD_H);
            PaladiumGui.centeredLabel(g, Component.translatable("job.repalamod." + job.id()), middle, y + CARD_Y + 4, over ? job.color : PaladiumGui.WHITE);
            logo(g, job, middle, y + CARD_Y + 50, 72, over);
            level(g, job, level, middle - 13, y + CARD_Y + 74, 26, 18);
        }
        if (!Profiles.current().is(Toggle.QUESTS)) {
            PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.jobs.choose"), x + 21, y + QUEST_Y, windowWidth - 42, 1, 3, PaladiumGui.MUTED);
            return;
        }
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.quests"), x + 21, y + QUEST_Y - 9, PaladiumGui.WHITE);
        for (int i = 0; i < 3; i++) QuestScreen.card(g, i, x + 20 + i * (QUEST_W + 3), y + QUEST_Y, QUEST_W, QUEST_H, mouseX, mouseY);
    }

    private static float progress(Job job) {
        int experience = JobsClient.experience(job), level = Job.levelOf(experience);
        return level == Job.MAX_LEVEL ? 1 : (experience - Job.total(level)) / (float) (Job.total(level + 1) - Job.total(level));
    }

    /** Its hexagon fills with the colour of the job as the next level comes. */
    private static void logo(GuiGraphics g, Job job, int middleX, int middleY, int size, boolean over) {
        int w = Math.round(size * 0.75F), h = Math.round(size * 0.82F);
        PaladiumGui.tinted(g, "lucky/hexagon", middleX - w / 2, middleY - h / 2, w, h, over ? 0x5A5A66 : 0x323232);
        PaladiumGui.tintedUp(g, "lucky/hexagon", middleX - w / 2, middleY - h / 2, w, h, progress(job), job.color);
        PaladiumGui.sprite(g, "menu/logo_" + job.id(), middleX - size / 2, middleY - size / 2, size, size);
    }

    private static void level(GuiGraphics g, Job job, int level, int x, int y, int w, int h) {
        int dark = 0xFF000000 | (job.color >> 1 & 0x7F7F7F);
        g.pose().pushPose();
        g.pose().translate(0, 0, 10);
        g.fill(x, y, x + w, y + h, job.color);
        g.fill(x, y + h - 2, x + w, y + h, dark);
        PaladiumWidgets.small(g, Component.literal("LVL."), x + w / 2.0F - 5, y + 2, 0.5F, 0xFFFFFFFF);
        PaladiumGui.centeredLabel(g, Component.literal(String.valueOf(level)), x + w / 2.0F, y + 8, PaladiumGui.WHITE);
        g.pose().popPose();
    }

    private void page(GuiGraphics g, Job job, int x, int y, int mouseX, int mouseY) {
        int experience = JobsClient.experience(job), level = Job.levelOf(experience), right = x + 150, w = windowWidth - 150 - 22;
        boolean top = level == Job.MAX_LEVEL;
        logo(g, job, x + 83, y + 112, 124, false);
        PaladiumGui.centeredLabel(g, Component.translatable("job.repalamod." + job.id()), x + 83, y + 42, job.color);
        level(g, job, level, x + 83 - 17, y + 158, 34, 22);

        PaladiumGui.sprite(g, "menu/xp", right, y + 38, 12, 12);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.experience"), right + 17, y + 42, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.level", level), right, y + 56, job.color);
        Component count = top ? Component.translatable("screen.repalamod.jobs.max") : Component.literal((experience - Job.total(level)) + " / " + (Job.total(level + 1) - Job.total(level)) + " XP");
        PaladiumGui.label(g, count, right + w - PaladiumGui.labelWidth(count), y + 56, PaladiumGui.MUTED);
        g.fill(right, y + 65, right + w, y + 73, 0xFF0C1E15);
        g.fill(right, y + 65, right + Math.round(w * progress(job)), y + 73, PaladiumGui.GREEN);
        PaladiumGui.outline(g, right, y + 65, w, 8, 0xFF00A844);

        PaladiumGui.sprite(g, "menu/category", right, y + 80, 12, 12);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.how"), right + 17, y + 84, PaladiumGui.WHITE);
        PaladiumWidgets.smallLines(g, Component.translatable("job.repalamod." + job.id() + ".info"), right, y + 96, w, 0.85F, 3, 0xFFC8C8D0);

        PaladiumGui.sprite(g, "menu/reward", right, y + 124, 12, 12);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.rewards"), right + 17, y + 128, PaladiumGui.WHITE);
        gain(g, Component.translatable("screen.repalamod.jobs.now"), job, level, right, y + 140, w);
        if (!top) gain(g, Component.translatable("screen.repalamod.jobs.level", level + 1), job, level + 1, right, y + 158, w);
        button(g, Component.translatable("screen.repalamod.back"), right, y + 179, w, 15, mouseX, mouseY, true);
    }

    private static void gain(GuiGraphics g, Component name, Job job, int level, int x, int y, int w) {
        PaladiumWidgets.row(g, x, y, w, 15, false);
        PaladiumWidgets.small(g, name, x + 5, y + 5, 0.75F, PaladiumGui.MUTED);
        Component text = Component.translatable("job.repalamod." + job.id() + ".bonus", job.bonus(level));
        float scale = Math.min(0.75F, (w - 52) / (float) net.minecraft.client.Minecraft.getInstance().font.width(text));
        PaladiumWidgets.small(g, text, x + 48, y + 5, scale, PaladiumGui.WHITE);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (chosen != null) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + 150, y + 179, windowWidth - 172, 15)) return false;
            chosen = null;
            return true;
        }
        for (Job job : Job.values()) {
            if (!PaladiumGui.inside(mouseX, mouseY, card(x, job), y + CARD_Y, CARD_W, CARD_H)) continue;
            chosen = job;
            return true;
        }
        if (!Profiles.current().is(Toggle.QUESTS) || !PaladiumGui.inside(mouseX, mouseY, x + 20, y + QUEST_Y, 3 * QUEST_W + 6, QUEST_H)) return false;
        minecraft.setScreen(new QuestScreen());
        return true;
    }
}
