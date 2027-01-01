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
 * The four jobs in a column, as in the older versions of the server; the chosen one fills the rest: its level, then the
 * road of its levels with what each one gives and allows, or what pays experience, or the quests of the day.
 */
public class JobsScreen extends HubScreen {
    private static final int W = 420, H = 236, CARD_X = 12, CARD_Y = 38, CARD_W = 100, CARD_H = 44, CARD_ROW = 46, LEFT = 122, WIDE = W - 16 - LEFT, TABS_Y = 84, TOP = 104;
    private static final int STOPS = 5, STOP_W = 56, STOP_H = 112, SOURCE_H = 16, SOURCES = 14, LOCKED = 0xFF55555F;

    private enum Tab { LEVELS, EXPERIENCE, QUESTS }

    /** Kept while the window is closed. */
    private static Job chosen = Job.MINER;
    private static Tab tab = Tab.LEVELS;
    private int first;
    private ItemStack hovered = ItemStack.EMPTY;

    public JobsScreen() {
        super(Page.JOBS, W, H);
    }

    @Override
    protected void init() {
        if (Profiles.current().is(Toggle.QUESTS)) QuestScreen.refresh();
        open(tab == Tab.QUESTS && !Profiles.current().is(Toggle.QUESTS) ? Tab.LEVELS : tab);
    }

    private static List<Tab> tabs() {
        return Profiles.current().is(Toggle.QUESTS) ? List.of(Tab.values()) : List.of(Tab.LEVELS, Tab.EXPERIENCE);
    }

    private static int dark(int color) {
        return 0xFF000000 | (color >> 1 & 0x7F7F7F);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        hovered = ItemStack.EMPTY;
        for (Job job : Job.values()) card(g, job, x + CARD_X, y + CARD_Y + job.ordinal() * CARD_ROW, mouseX, mouseY);
        int left = x + LEFT;
        header(g, left, y + CARD_Y);
        List<Tab> tabs = tabs();
        int w = WIDE / tabs.size();
        for (int i = 0; i < tabs.size(); i++) PaladiumWidgets.tab(g, Component.translatable("screen.repalamod.jobs.tab." + tabs.get(i).name().toLowerCase(java.util.Locale.ROOT)), left + i * w, y + TABS_Y, w - 1, 15, tabs.get(i) == tab, mouseX, mouseY);
        switch (tab) {
            case LEVELS -> road(g, left, y + TOP, mouseX, mouseY);
            case EXPERIENCE -> sources(g, left, y + TOP);
            case QUESTS -> {
                for (int i = 0; i < 3; i++) QuestScreen.card(g, i, left + i * 95, y + TOP + 4, 92, 52, mouseX, mouseY);
                PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.jobs.quests.info"), left + 2, y + TOP + 64, WIDE - 4, 0.8F, 3, PaladiumGui.MUTED);
            }
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    private static void card(GuiGraphics g, Job job, int x, int y, int mouseX, int mouseY) {
        int level = Job.levelOf(JobsClient.experience(job));
        boolean mine = job == chosen, over = PaladiumGui.inside(mouseX, mouseY, x, y, CARD_W, CARD_H);
        g.fill(x, y, x + CARD_W, y + CARD_H, mine ? 0xFF34343E : over ? 0xFF2C2B33 : PaladiumGui.PANEL);
        g.fill(x, y, x + (mine ? 3 : 1), y + CARD_H, mine || over ? job.color : LOCKED);
        logo(g, job, x + 23, y + 21, 42, over);
        PaladiumWidgets.fitted(g, Component.translatable("job.repalamod." + job.id()), x + 45, y + 9, CARD_W - 48, mine || over ? PaladiumGui.WHITE : 0xFFC8C8D0);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.level", level), x + 45, y + 19, 0.75F, job.color);
        g.fill(x + 45, y + 31, x + CARD_W - 5, y + 35, 0xFF111114);
        g.fill(x + 45, y + 31, x + 45 + Math.round((CARD_W - 50) * Job.progress(JobsClient.experience(job))), y + 35, job.color);
    }

    /** Its hexagon fills with the colour of the job as the next level comes. */
    private static void logo(GuiGraphics g, Job job, int middleX, int middleY, int size, boolean over) {
        int w = Math.round(size * 0.75F), h = Math.round(size * 0.82F);
        PaladiumGui.tinted(g, "lucky/hexagon", middleX - w / 2, middleY - h / 2, w, h, over ? 0x5A5A66 : 0x323232);
        PaladiumGui.tintedUp(g, "lucky/hexagon", middleX - w / 2, middleY - h / 2, w, h, Job.progress(JobsClient.experience(job)), job.color);
        PaladiumGui.sprite(g, "menu/logo_" + job.id(), middleX - size / 2, middleY - size / 2, size, size);
    }

    private void header(GuiGraphics g, int x, int y) {
        int experience = JobsClient.experience(chosen), level = Job.levelOf(experience);
        boolean top = level == Job.maxLevel();
        PaladiumGui.title(g, Component.translatable("job.repalamod." + chosen.id()), x, y, 150, chosen.color, dark(chosen.color));
        Component count = top ? Component.translatable("screen.repalamod.jobs.max") : Component.literal((experience - Job.total(level)) + " / " + (Job.total(level + 1) - Job.total(level)) + " XP");
        PaladiumWidgets.small(g, count, x + WIDE - font.width(count) * 0.8F, y + 7, 0.8F, PaladiumGui.MUTED);
        g.fill(x, y + 19, x + WIDE, y + 30, 0xFF111114);
        int filled = Math.round((WIDE - 2) * Job.progress(experience));
        g.fill(x + 1, y + 20, x + 1 + filled, y + 29, chosen.color);
        g.fill(x + 1, y + 27, x + 1 + filled, y + 29, dark(chosen.color));
        PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.jobs.level", level), x + WIDE / 2.0F, y + 22, PaladiumGui.WHITE);
        PaladiumWidgets.small(g, Component.translatable("job.repalamod." + chosen.id() + ".bonus", chosen.bonus(level)), x, y + 34, 0.75F, 0xFFC8C8D0);
    }

    private int size() {
        if (tab == Tab.LEVELS) return Job.STEPS + (Job.isEndless() ? 1 : 0);
        return tab == Tab.EXPERIENCE ? ((int) JobSources.ALL.stream().filter(source -> source.job() == chosen).count() + 1) / 2 : 0;
    }

    private int shown() {
        return tab == Tab.LEVELS ? STOPS : SOURCES / 2;
    }

    /** The levels one after the other, joined by a line: a stop holds the number, the prizes, then what may be crafted from there on. */
    private void road(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int now = Job.levelOf(JobsClient.experience(chosen));
        for (int i = 0; i < STOPS && first + i < size(); i++) {
            int step = first + i + 1, left = x + i * (STOP_W + 1), middle = left + STOP_W / 2;
            boolean after = step > Job.STEPS;
            int level = after ? Job.levelOfStep(Job.STEPS) + 1 : Job.levelOfStep(step);
            boolean reached = now >= level, next = !reached && Job.step(now) == step - 1;
            int color = reached || next ? chosen.color : LOCKED;
            if (step < size() && i < STOPS - 1) g.fill(middle, y + 9, middle + STOP_W + 1, y + 12, now >= Job.levelOfStep(Math.min(Job.STEPS, step + 1)) ? chosen.color : 0xFF34343E);
            if (i == 0 && first > 0) g.fill(left, y + 9, middle, y + 12, reached ? chosen.color : 0xFF34343E);
            g.fill(left, y + 24, left + STOP_W - 1, y + STOP_H, reached ? 0xFF26262C : PaladiumGui.PANEL);
            if (reached || next) PaladiumGui.outline(g, left, y + 24, STOP_W - 1, STOP_H - 24, next ? chosen.color : dark(chosen.color));
            PaladiumGui.tinted(g, "lucky/hexagon", middle - 10, y - 1, 21, 23, color);
            if (!reached) PaladiumGui.tinted(g, "lucky/hexagon", middle - 8, y + 1, 17, 19, 0x1E1E24);
            PaladiumGui.centeredLabel(g, Component.literal(after ? "+" : String.valueOf(level)), middle + 0.5F, y + 8, reached ? PaladiumGui.WHITE : color);
            if (after) {
                PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.jobs.endless." + (Profiles.current().is(Toggle.JOB_ENDLESS_GIFTS) ? "on" : "off")), left + 4, y + 30, STOP_W - 8, 0.65F, 11, 0xFFC8C8D0);
                continue;
            }
            int row = y + 28;
            PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.gifts"), left + 4, row, 0.65F, reached ? PaladiumGui.GREEN : PaladiumGui.MUTED);
            if (Profiles.current().is(Toggle.ECONOMY)) PaladiumWidgets.small(g, Economy.text(JobTable.money(level)), left + 4, row + 7, 0.7F, PaladiumGui.GREEN);
            items(g, JobTable.gifts(chosen, level), left + 3, row + 14, 1, mouseX, mouseY);
            PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.unlocks"), left + 4, row + 31, 0.65F, reached ? PaladiumGui.GREEN : PaladiumGui.MUTED);
            List<ItemStack> unlocks = JobTable.unlocks(chosen, step);
            if (unlocks.isEmpty()) PaladiumWidgets.small(g, Component.literal("-"), left + 4, row + 40, 0.75F, PaladiumGui.MUTED);
            items(g, unlocks, left + 3, row + 38, 4, mouseX, mouseY);
        }
        // one mark for each stop of the road: it is clicked on as well as rolled
        int size = size(), thumb = Math.max(12, WIDE * STOPS / size);
        g.fill(x, y + STOP_H + 4, x + WIDE, y + STOP_H + 7, 0xFF34343E);
        g.fill(x + (WIDE - thumb) * first / Math.max(1, size - STOPS), y + STOP_H + 4, x + (WIDE - thumb) * first / Math.max(1, size - STOPS) + thumb, y + STOP_H + 7, chosen.color);
    }

    private void items(GuiGraphics g, List<ItemStack> stacks, int x, int y, int rows, int mouseX, int mouseY) {
        int across = rows == 1 ? 3 : 4, cell = rows == 1 ? 16 : 12;
        for (int i = 0; i < Math.min(stacks.size(), rows * across); i++) {
            int left = x + i % across * cell, top = y + i / across * cell;
            float scale = rows == 1 ? 0.9F : 0.75F;
            g.pose().pushPose();
            g.pose().translate(left, top, 0);
            g.pose().scale(scale, scale, 1);
            g.renderItem(stacks.get(i), 0, 0);
            g.renderItemDecorations(font, stacks.get(i), 0, 0);
            g.pose().popPose();
            if (PaladiumGui.inside(mouseX, mouseY, left, top, cell, cell)) hovered = stacks.get(i);
        }
    }

    /** Two columns: what is done, its experience, and the levels between which it pays. */
    private void sources(GuiGraphics g, int x, int y) {
        int step = Job.step(Job.levelOf(JobsClient.experience(chosen))), w = (WIDE - 8) / 2;
        List<JobSources.Source> all = JobSources.ALL.stream().filter(source -> source.job() == chosen).toList();
        for (int i = 0; i < SOURCES && first * 2 + i < all.size(); i++) {
            JobSources.Source source = all.get(first * 2 + i);
            int left = x + i % 2 * (w + 2), top = y + i / 2 * SOURCE_H;
            boolean open = source.open(step);
            g.fill(left, top, left + w, top + SOURCE_H - 1, PaladiumGui.PANEL);
            g.renderItem(source.stack(), left + 1, top - 1);
            Component gain = Component.literal("+" + source.experience() + " XP"), name = source.name();
            float right = left + w - 3 - font.width(gain) * 0.75F;
            PaladiumWidgets.small(g, gain, right, top + 5, 0.75F, open ? chosen.color : PaladiumGui.MUTED);
            PaladiumWidgets.small(g, name, left + 19, top + 2, Math.min(0.75F, (right - left - 22) / font.width(name)), open ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            int from = Job.levelOfStep(source.from());
            Component range = source.to() == Job.STEPS ? Component.translatable("screen.repalamod.jobs.from", from) : Component.translatable("screen.repalamod.jobs.between", from, Job.levelOfStep(source.to() + 1) - 1);
            PaladiumWidgets.small(g, range, left + 19, top + 9, 0.6F, open ? PaladiumGui.GREEN : step < source.from() ? PaladiumGui.RED : PaladiumGui.MUTED);
        }
        PaladiumWidgets.scrollBar(g, x + WIDE - 3, y, SOURCES / 2 * SOURCE_H - 1, first, SOURCES / 2, size());
    }

    private void open(Tab chosenTab) {
        tab = chosenTab;
        // the road opens a little before the step in progress
        first = tab == Tab.LEVELS ? Job.step(Job.levelOf(JobsClient.experience(chosen))) - 2 : 0;
        wheel(0, 0, 0);
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        first = Math.max(0, Math.min(size() - shown(), first + way));
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        for (Job job : Job.values()) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + CARD_X, y + CARD_Y + job.ordinal() * CARD_ROW, CARD_W, CARD_H)) continue;
            chosen = job;
            open(tab);
            return true;
        }
        int left = x + LEFT;
        List<Tab> tabs = tabs();
        int w = WIDE / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, left + i * w, y + TABS_Y, w - 1, 15)) continue;
            open(tabs.get(i));
            return true;
        }
        if (tab == Tab.LEVELS && PaladiumGui.inside(mouseX, mouseY, left, y + TOP + STOP_H + 1, WIDE, 9)) {
            first = (int) Math.round((mouseX - left) / WIDE * (size() - STOPS));
            wheel(0, 0, 0);
            return true;
        }
        if (tab != Tab.QUESTS || !PaladiumGui.inside(mouseX, mouseY, left, y + TOP + 4, WIDE, 52)) return false;
        minecraft.setScreen(new QuestScreen());
        return true;
    }
}
