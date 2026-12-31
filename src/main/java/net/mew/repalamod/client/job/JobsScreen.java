package net.mew.repalamod.client.job;

import java.util.List;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.client.hub.QuestScreen;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.JobSources;
import net.mew.repalamod.content.job.JobTable;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The four jobs side by side with the quests of the day under them; a click opens the pages of one job: where the player
 * is, what each level gives and allows, and what pays experience.
 */
public class JobsScreen extends HubScreen {
    private static final int CARD_W = 73, CARD_X = 19, CARD_Y = 36, CARD_H = 98, QUEST_Y = 150, QUEST_W = 95, QUEST_H = 46;
    private static final int LIST_X = 19, LIST_Y = 34, LIST_W = 292, TIER_H = 37, TIERS = 4, SOURCE_H = 18, SOURCES = 8, TABS_Y = 185, TAB_W = 73;
    private static final int LOCKED = 0xFF55555F;

    private enum Tab { BACK, JOB, LEVELS, EXPERIENCE }

    @Nullable
    private Job chosen;
    private Tab tab = Tab.JOB;
    private int first;
    private ItemStack hovered = ItemStack.EMPTY;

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
            hovered = ItemStack.EMPTY;
            switch (tab) {
                case LEVELS -> levels(g, chosen, x + LIST_X, y + LIST_Y, mouseX, mouseY);
                case EXPERIENCE -> sources(g, chosen, x + LIST_X, y + LIST_Y);
                default -> page(g, chosen, x, y);
            }
            for (Tab each : Tab.values()) {
                Component name = Component.translatable(each == Tab.BACK ? "screen.repalamod.back" : "screen.repalamod.jobs.tab." + each.name().toLowerCase(java.util.Locale.ROOT));
                PaladiumWidgets.tab(g, name, x + LIST_X + each.ordinal() * TAB_W, y + TABS_Y, TAB_W - 1, 14, each == tab, mouseX, mouseY);
            }
            if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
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

    /** Its hexagon fills with the colour of the job as the next level comes. */
    private static void logo(GuiGraphics g, Job job, int middleX, int middleY, int size, boolean over) {
        int w = Math.round(size * 0.75F), h = Math.round(size * 0.82F);
        PaladiumGui.tinted(g, "lucky/hexagon", middleX - w / 2, middleY - h / 2, w, h, over ? 0x5A5A66 : 0x323232);
        PaladiumGui.tintedUp(g, "lucky/hexagon", middleX - w / 2, middleY - h / 2, w, h, Job.progress(JobsClient.experience(job)), job.color);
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

    private void page(GuiGraphics g, Job job, int x, int y) {
        int experience = JobsClient.experience(job), level = Job.levelOf(experience), right = x + 150, w = windowWidth - 150 - 22;
        boolean top = level == Job.maxLevel();
        logo(g, job, x + 83, y + 112, 124, false);
        PaladiumGui.centeredLabel(g, Component.translatable("job.repalamod." + job.id()), x + 83, y + 42, job.color);
        level(g, job, level, x + 83 - 17, y + 158, 34, 22);

        PaladiumGui.sprite(g, "menu/xp", right, y + 38, 12, 12);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.experience"), right + 17, y + 42, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.level", level), right, y + 56, job.color);
        Component count = top ? Component.translatable("screen.repalamod.jobs.max") : Component.literal((experience - Job.total(level)) + " / " + (Job.total(level + 1) - Job.total(level)) + " XP");
        PaladiumGui.label(g, count, right + w - PaladiumGui.labelWidth(count), y + 56, PaladiumGui.MUTED);
        g.fill(right, y + 65, right + w, y + 73, 0xFF0C1E15);
        g.fill(right, y + 65, right + Math.round(w * Job.progress(JobsClient.experience(job))), y + 73, PaladiumGui.GREEN);
        PaladiumGui.outline(g, right, y + 65, w, 8, 0xFF00A844);

        PaladiumGui.sprite(g, "menu/category", right, y + 80, 12, 12);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.how"), right + 17, y + 84, PaladiumGui.WHITE);
        PaladiumWidgets.smallLines(g, Component.translatable("job.repalamod." + job.id() + ".info"), right, y + 96, w, 0.85F, 3, 0xFFC8C8D0);

        PaladiumGui.sprite(g, "menu/reward", right, y + 124, 12, 12);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.rewards"), right + 17, y + 128, PaladiumGui.WHITE);
        gain(g, Component.translatable("screen.repalamod.jobs.now"), job, level, right, y + 140, w);
        int step = Job.step(level);
        if (step < Job.STEPS) gain(g, Component.translatable("screen.repalamod.jobs.level", Job.levelOfStep(step + 1)), job, Job.levelOfStep(step + 1), right, y + 158, w);
    }

    private int size() {
        if (tab == Tab.LEVELS) return Job.STEPS + (Job.isEndless() ? 1 : 0);
        return tab == Tab.EXPERIENCE ? (int) JobSources.ALL.stream().filter(source -> source.job() == chosen).count() : 0;
    }

    private int shown() {
        return tab == Tab.LEVELS ? TIERS : SOURCES;
    }

    /** One line by step of the table: its level, what it gives, what it allows. */
    private void levels(GuiGraphics g, Job job, int x, int y, int mouseX, int mouseY) {
        int now = Job.levelOf(JobsClient.experience(job));
        for (int i = 0; i < TIERS && first + i < size(); i++) {
            int step = first + i + 1, top = y + i * TIER_H;
            boolean after = step > Job.STEPS;
            int level = after ? Job.levelOfStep(Job.STEPS) + 1 : Job.levelOfStep(step);
            boolean reached = now >= level, next = !reached && Job.step(now) == step - 1;
            PaladiumWidgets.row(g, x, top, LIST_W - 6, TIER_H - 2, false);
            if (reached || next) PaladiumGui.outline(g, x, top, LIST_W - 6, TIER_H - 2, reached ? 0xFF2E8B45 : job.color);
            int color = reached || next ? job.color : LOCKED;
            g.fill(x + 4, top + 7, x + 32, top + 28, color);
            g.fill(x + 4, top + 26, x + 32, top + 28, 0xFF000000 | (color >> 1 & 0x7F7F7F));
            PaladiumWidgets.small(g, Component.literal("LVL."), x + 13, top + 9, 0.5F, 0xFFFFFFFF);
            PaladiumGui.centeredLabel(g, Component.literal(after ? "100+" : String.valueOf(level)), x + 18, top + 17, PaladiumGui.WHITE);
            PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.gifts"), x + 37, top + 7, 0.75F, reached ? PaladiumGui.GREEN : 0xFFC8C8D0);
            if (after) {
                PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.jobs.endless." + (Profiles.current().is(Toggle.JOB_ENDLESS_GIFTS) ? "on" : "off")), x + 84, top + 5, LIST_W - 96, 0.75F, 3, 0xFFC8C8D0);
                continue;
            }
            Component money = Economy.text(JobTable.money(level));
            boolean paid = Profiles.current().is(Toggle.ECONOMY);
            if (paid) PaladiumWidgets.small(g, money, x + 84, top + 7, 0.75F, PaladiumGui.GREEN);
            items(g, JobTable.gifts(job, level), x + (paid ? 134 : 82), top + 1, mouseX, mouseY);
            PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.unlocks"), x + 37, top + 23, 0.75F, reached ? PaladiumGui.GREEN : 0xFFC8C8D0);
            var unlocks = JobTable.unlocks(job, step);
            if (unlocks.isEmpty()) PaladiumWidgets.small(g, Component.literal("-"), x + 84, top + 23, 0.75F, PaladiumGui.MUTED);
            items(g, unlocks, x + 82, top + 18, mouseX, mouseY);
        }
        PaladiumWidgets.scrollBar(g, x + LIST_W - 3, y, TIERS * TIER_H - 2, first, TIERS, size());
    }

    private void items(GuiGraphics g, List<ItemStack> stacks, int x, int y, int mouseX, int mouseY) {
        for (int i = 0; i < stacks.size(); i++) {
            int left = x + i * 17;
            g.renderItem(stacks.get(i), left, y);
            g.renderItemDecorations(font, stacks.get(i), left, y);
            if (PaladiumGui.inside(mouseX, mouseY, left, y, 16, 16)) hovered = stacks.get(i);
        }
    }

    /** One line by source: its experience, and the levels between which it pays. */
    private void sources(GuiGraphics g, Job job, int x, int y) {
        int step = Job.step(Job.levelOf(JobsClient.experience(job)));
        List<JobSources.Source> all = JobSources.ALL.stream().filter(source -> source.job() == job).toList();
        for (int i = 0; i < SOURCES && first + i < all.size(); i++) {
            JobSources.Source source = all.get(first + i);
            int top = y + i * SOURCE_H, color = source.open(step) ? PaladiumGui.WHITE : PaladiumGui.MUTED;
            PaladiumWidgets.row(g, x, top, LIST_W - 6, SOURCE_H - 1, false);
            g.renderItem(source.stack(), x + 3, top);
            PaladiumWidgets.fitted(g, source.name(), x + 24, top + 6, 130, color);
            Component gain = Component.literal("+" + source.experience() + " XP");
            PaladiumGui.label(g, gain, x + 200 - PaladiumGui.labelWidth(gain), top + 6, source.open(step) ? job.color : PaladiumGui.MUTED);
            int from = Job.levelOfStep(source.from());
            Component range = source.to() == Job.STEPS ? Component.translatable("screen.repalamod.jobs.from", from) : Component.translatable("screen.repalamod.jobs.between", from, Job.levelOfStep(source.to() + 1) - 1);
            PaladiumGui.label(g, range, x + LIST_W - 12 - PaladiumGui.labelWidth(range), top + 6, source.open(step) ? PaladiumGui.GREEN : step < source.from() ? PaladiumGui.RED : PaladiumGui.MUTED);
        }
        PaladiumWidgets.scrollBar(g, x + LIST_W - 3, y, SOURCES * SOURCE_H - 1, first, SOURCES, all.size());
    }

    private void open(Tab chosenTab) {
        tab = chosenTab;
        // the list opens on the step in progress
        first = tab == Tab.LEVELS ? Job.step(Job.levelOf(JobsClient.experience(chosen))) - 1 : 0;
        wheel(0, 0, 0);
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        first = Math.max(0, Math.min(size() - shown(), first + way));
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
            for (Tab each : Tab.values()) {
                if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X + each.ordinal() * TAB_W, y + TABS_Y, TAB_W - 1, 14)) continue;
                if (each == Tab.BACK) chosen = null;
                else open(each);
                return true;
            }
            return false;
        }
        for (Job job : Job.values()) {
            if (!PaladiumGui.inside(mouseX, mouseY, card(x, job), y + CARD_Y, CARD_W, CARD_H)) continue;
            chosen = job;
            open(Tab.JOB);
            return true;
        }
        if (!Profiles.current().is(Toggle.QUESTS) || !PaladiumGui.inside(mouseX, mouseY, x + 20, y + QUEST_Y, 3 * QUEST_W + 6, QUEST_H)) return false;
        minecraft.setScreen(new QuestScreen());
        return true;
    }
}
