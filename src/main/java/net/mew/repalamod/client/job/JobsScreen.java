package net.mew.repalamod.client.job;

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
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The jobs as on Paladium: the four of them side by side over the quests of the day, then a page for one job, the table
 * of its levels, and what gives experience.
 */
public class JobsScreen extends HubScreen {
    public enum View { HOME, JOB, LEVELS, SOURCES }

    private static final int W = 420, H = 236, SIDE = 8;
    private static final int HEX_W = 56, HEX_H = 68, HEX_Y = 76, FIRST = SIDE + 62, PITCH = 94, QUEST_Y = 187, QUEST_W = 121, QUEST_H = 38, TOKEN_X = W - 16, TOKEN_Y = 118;
    private static final int RIGHT = 225, RIGHT_W = 158, LIST_X = 24, LIST_W = 360, LIST_Y = 76, LIST_H = 146, ROW = 22, SOURCE_ROW = 17;
    /** Of the picture of the hexagon: the middle of the large one, and of the small one on top. */
    private static final float MIDDLE = 0.553F, TOP = 0.098F;
    private static final int LOCKED = 0xFF3A3A42;

    private final View view;
    private final Job job;
    private EditBox search;
    private List<Integer> levels = List.of();
    private float scroll, goal;
    private boolean dragged;
    private long frame = System.currentTimeMillis();
    private ItemStack hovered = ItemStack.EMPTY;
    private Component hint;

    public JobsScreen() {
        this(View.HOME, Job.MINER);
    }

    public JobsScreen(View view, Job job) {
        super(Page.JOBS, W, H);
        this.view = view;
        this.job = job;
    }

    @Override
    protected boolean isInner() {
        return view != View.HOME;
    }

    @Override
    protected Screen before() {
        return view == View.HOME ? super.before() : view == View.JOB ? new JobsScreen() : new JobsScreen(View.JOB, job);
    }

    @Override
    protected void init() {
        if (view == View.HOME && Profiles.current().is(Toggle.QUESTS)) QuestScreen.refresh();
        if (view != View.LEVELS) return;
        String typed = search == null ? null : search.getValue();
        search = new EditBox(font, left() + LIST_X + LIST_W - 74, top() + 40, 72, 9, Component.translatable("screen.repalamod.jobs.search"));
        search.setBordered(false);
        search.setHint(Component.translatable("screen.repalamod.jobs.search").withStyle(style -> style.withColor(0x77777F)));
        search.setResponder(text -> {
            filter(text);
            goal = scroll = 0;
        });
        addRenderableWidget(search);
        filter("");
        if (typed != null) search.setValue(typed);
        // the table opens where the player is
        else goal = scroll = limit(ROW * (Job.levelOf(JobsClient.experience(job)) - 3));
    }

    private static int last() {
        return Job.levelOfStep(Job.STEPS) + (Job.isEndless() ? 1 : 0);
    }

    /** The levels that give or allow something with this name. */
    private void filter(String text) {
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        levels = IntStream.rangeClosed(1, last()).filter(level -> wanted.isEmpty() || String.valueOf(level).equals(wanted)
                || JobTable.gifts(job, level).stream().anyMatch(stack -> named(stack, wanted)) || unlocks(level).stream().anyMatch(stack -> named(stack, wanted))).boxed().toList();
    }

    private static boolean named(ItemStack stack, String wanted) {
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted);
    }

    private List<ItemStack> unlocks(int level) {
        int step = Job.step(level);
        return Job.levelOfStep(step) == level ? JobTable.unlocks(job, step) : List.of();
    }

    private static int dark(int color) {
        return 0xFF000000 | (color >> 1 & 0x7F7F7F);
    }

    // --- Drawing ------------------------------------------------------------------------------------------------------

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x + SIDE, y, W - 2 * SIDE, H);
        g.pose().pushPose();
        g.pose().translate(x + SIDE + 30, y + 21, 0);
        g.pose().scale(1.2F, 1.2F, 1);
        PaladiumGui.title(g, title, 0, 0, 190);
        g.pose().popPose();
    }

    @Override
    protected int closeX() {
        return W - SIDE - 27;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        hovered = ItemStack.EMPTY;
        hint = null;
        long now = System.currentTimeMillis();
        scroll = Math.abs(goal - scroll) < 0.3F ? goal : Mth.lerp(1 - (float) Math.exp((frame - now) / 60.0), scroll, goal);
        frame = now;
        switch (view) {
            case HOME -> home(g, x, y, mouseX, mouseY);
            case JOB -> job(g, x, y, mouseX, mouseY);
            case LEVELS -> levels(g, x, y, mouseX, mouseY);
            case SOURCES -> sources(g, x, y);
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
        else if (hint != null) g.renderTooltip(font, hint, mouseX, mouseY);
    }

    /** The hexagon of a job: its ring goes round with the experience of the level, and its picture comes out of it. */
    private static void hexagon(GuiGraphics g, Job job, float centerX, float y, float w) {
        float h = w * HEX_H / HEX_W, logo = w * 76 / 56, emblem = w * 9 / 56, x = centerX - w / 2;
        sprite(g, "job/hexagon", x, y, w, h);
        PaladiumGui.round(g, "job/ring", x, y, w, h, MIDDLE, Job.progress(JobsClient.experience(job)), job.color);
        sprite(g, "menu/logo_" + job.id(), centerX - logo / 2, y + h * MIDDLE - logo / 2, logo, logo);
        sprite(g, "job/icon_" + job.id(), centerX - emblem / 2, y + h * TOP - emblem / 2, emblem, emblem);
    }

    private static void sprite(GuiGraphics g, String name, float x, float y, float w, float h) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / 64, h / 64, 1);
        PaladiumGui.sprite(g, name, 0, 0, 64, 64);
        g.pose().popPose();
    }

    private static void number(GuiGraphics g, String number, float centerX, float y, float scale) {
        g.pose().pushPose();
        g.pose().translate(centerX, y, 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.centeredTitle(g, Component.literal(number), 0, 0, 200, PaladiumGui.WHITE, 0x40000000);
        g.pose().popPose();
    }

    private static int jobAt(int x, int y, double mouseX, double mouseY) {
        for (Job job : Job.values()) if (PaladiumGui.inside(mouseX, mouseY, x + FIRST + job.ordinal() * PITCH - 36, y + 58, 72, 102)) return job.ordinal();
        return -1;
    }

    private void home(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int over = jobAt(x, y, mouseX, mouseY);
        for (Job each : Job.values()) {
            float center = x + FIRST + each.ordinal() * PITCH, w = HEX_W * (over == each.ordinal() ? 1.07F : 1);
            PaladiumGui.centeredLabel(g, Component.translatable("job.repalamod." + each.id()), center, y + 63, over == each.ordinal() ? each.color : PaladiumGui.WHITE);
            hexagon(g, each, center, y + HEX_Y - (w - HEX_W) / 2, w);
            int left = Math.round(center) - 14, top = y + HEX_Y + 60;
            g.pose().pushPose();
            g.pose().translate(0, 0, 10);
            g.fill(left, top, left + 28, top + 19, each.color);
            g.fill(left, top + 17, left + 28, top + 19, dark(each.color));
            String level = String.valueOf(Job.levelOf(JobsClient.experience(each)));
            PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.lvl"), center - font.width(Component.translatable("screen.repalamod.jobs.lvl")) * 0.25F, top + 1, 0.5F, PaladiumGui.WHITE);
            number(g, level, center, top + (level.length() > 3 ? 9 : 7.8F), level.length() > 3 ? 0.4F : 0.55F);
            g.pose().popPose();
        }
        // percent over the usual pace of the jobs
        long bonus = Math.round(Profiles.current().get(Rate.JOB_XP) * 100 - 100);
        Component multiplier = Component.translatable("screen.repalamod.jobs.multiplier").append("  ").append(Component.literal((bonus > 0 ? "+" : "") + bonus + "%").withStyle(style -> style.withBold(true)));
        PaladiumWidgets.small(g, multiplier, x + W - 24 - font.width(multiplier) * 0.7F, y + 176, 0.7F, PaladiumGui.WHITE);
        if (Profiles.current().is(Toggle.QUESTS)) {
            PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.daily"), x + 24, y + 176, PaladiumGui.WHITE);
            for (int i = 0; i < 3; i++) QuestScreen.card(g, i, x + 24 + i * (QUEST_W + 4), y + QUEST_Y, QUEST_W, QUEST_H, mouseX, mouseY);
        }
        if (Profiles.current().is(Toggle.JOB_TOKENS)) token(g, x, y, mouseX, mouseY);
    }

    private static boolean overToken(int x, int y, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + TOKEN_X - 15, y + TOKEN_Y - 17, 30, 34);
    }

    /** On the edge of the window. It beats while a card waits to be picked. */
    private void token(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int count = JobsClient.tokens().size();
        boolean over = overToken(x, y, mouseX, mouseY);
        float scale = over ? 1.08F : count > 0 ? 1 + 0.04F * Mth.sin(System.currentTimeMillis() % 1200 / 1200.0F * Mth.TWO_PI) : 1;
        g.pose().pushPose();
        g.pose().translate(x + TOKEN_X, y + TOKEN_Y, 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.tinted(g, "lucky/hexagon", -15, -17, 30, 34, PaladiumGui.EDGE);
        PaladiumGui.tinted(g, "lucky/hexagon", -14, -16, 28, 32, PaladiumGui.BACKGROUND);
        PaladiumGui.sprite(g, "job/token", -11, -13, 22, 26);
        if (count > 0) {
            PaladiumGui.tinted(g, "lucky/hexagon", 5, -17, 11, 12, 0xFFFFC122);
            PaladiumWidgets.small(g, Component.literal(String.valueOf(Math.min(99, count))), 10.7F - font.width(String.valueOf(Math.min(99, count))) * 0.35F, -13.5F, 0.7F, 0xFF3A2A00);
        }
        g.pose().popPose();
        if (over) hint = Component.translatable("screen.repalamod.jobs.tokens");
    }

    /** The button with a question mark. */
    private static boolean overHow(int x, int y, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + RIGHT + RIGHT_W - 11, y + 59, 11, 11);
    }

    private void job(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int experience = JobsClient.experience(job), level = Job.levelOf(experience);
        boolean top = level == Job.maxLevel();
        PaladiumGui.label(g, Component.translatable("job.repalamod." + job.id()), x + 38, y + 55, PaladiumGui.WHITE);
        hexagon(g, job, x + 112, y + 66, 110);
        Component bonus = Component.translatable("job.repalamod." + job.id() + ".bonus", job.bonus(level));
        PaladiumWidgets.small(g, bonus, x + 112 - font.width(bonus) * 0.375F, y + 210, 0.75F, 0xFFC8C8D0);

        int left = x + RIGHT, right = left + RIGHT_W;
        diamond(g, left + 5, y + 64, 0xFF25E251, "XP");
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.experience"), left + 14, y + 62, PaladiumGui.WHITE);
        boolean how = overHow(x, y, mouseX, mouseY);
        PaladiumGui.outline(g, right - 11, y + 59, 11, 11, how ? PaladiumGui.RED : PaladiumGui.WHITE);
        g.drawString(font, "?", right - 8, y + 61, how ? PaladiumGui.RED : PaladiumGui.WHITE, false);
        if (how) hint = Component.translatable("screen.repalamod.jobs.how");
        Component lvl = Component.translatable("screen.repalamod.jobs.lvl");
        PaladiumWidgets.small(g, lvl, left, y + 84, 0.6F, PaladiumGui.WHITE);
        PaladiumGui.title(g, Component.literal(String.valueOf(level)), left + font.width(lvl) * 0.6F + 1, y + 76, 60, PaladiumGui.WHITE, 0xFF5B5B5B);
        Component count = top ? Component.translatable("screen.repalamod.jobs.max") : Component.literal((experience - Job.total(level)) + "/" + (Job.total(level + 1) - Job.total(level)));
        PaladiumGui.label(g, count, right - PaladiumGui.labelWidth(count), y + 85, PaladiumGui.WHITE);
        g.fill(left, y + 93, right, y + 109, 0xFF323137);
        int filled = Math.round(RIGHT_W * Job.progress(experience));
        g.fill(left, y + 93, left + filled, y + 109, 0xFF5AD427);
        g.fill(left, y + 106, left + filled, y + 109, 0xFF34920C);

        diamond(g, left + 5, y + 122, 0xFFFFC122, "\u2756");
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.reward"), left + 14, y + 120, PaladiumGui.WHITE);
        // the next step of the table, where the gifts and the rights are
        int step = Math.min(Job.STEPS, Job.step(level) + 1), next = Job.levelOfStep(step);
        Component of = Component.translatable("screen.repalamod.jobs.level", next);
        if (level < next) PaladiumGui.label(g, of, right - PaladiumGui.labelWidth(of), y + 120, job.color);
        List<ItemStack> unlocks = level < next ? JobTable.unlocks(job, step) : List.of();
        row(g, left, y + 130, "reward", level < next ? JobTable.gifts(job, next) : List.of(), level < next ? JobTable.money(next) : 0, mouseX, mouseY);
        row(g, left, y + 152, "craft", unlocks, 0, mouseX, mouseY);
        row(g, left, y + 174, "use", unlocks, 0, mouseX, mouseY);
        button(g, Component.translatable("screen.repalamod.jobs.next"), left, y + 200, RIGHT_W, 16, mouseX, mouseY, true);
    }

    private static void diamond(GuiGraphics g, int centerX, int centerY, int color, String sign) {
        g.pose().pushPose();
        g.pose().translate(centerX, centerY, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(45));
        g.fill(-4, -4, 4, 4, dark(color));
        g.fill(-4, -4, 3, 3, color);
        g.pose().popPose();
        PaladiumWidgets.small(g, Component.literal(sign), centerX - net.minecraft.client.Minecraft.getInstance().font.width(sign) * 0.25F, centerY - 2, 0.5F, 0xFF1A1A1A);
    }

    private void row(GuiGraphics g, int x, int y, String name, List<ItemStack> stacks, long money, int mouseX, int mouseY) {
        g.fill(x, y, x + RIGHT_W, y + 20, 0xFF19181D);
        Component text = Component.translatable("screen.repalamod.jobs." + name);
        PaladiumWidgets.small(g, text, x + 8, y + 7, Math.min(0.75F, 74.0F / font.width(text)), PaladiumGui.WHITE);
        int shown = Math.min(stacks.size(), 5), at = x + RIGHT_W - 6 - shown * 14;
        for (int i = 0; i < shown; i++) item(g, stacks.get(i), at + i * 14, y + 4, 12, mouseX, mouseY);
        if (stacks.size() > shown) PaladiumWidgets.small(g, Component.literal("+" + (stacks.size() - shown)), at - 9, y + 8, 0.6F, PaladiumGui.MUTED);
        if (money > 0 && Profiles.current().is(Toggle.ECONOMY)) money(g, money, at - 15, y + 7, mouseX, mouseY);
    }

    private void money(GuiGraphics g, long money, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.sprite(g, "menu/dollar", x, y, 12, 7);
        if (PaladiumGui.inside(mouseX, mouseY, x - 1, y - 3, 14, 13)) hint = Economy.text(money);
    }

    private void item(GuiGraphics g, ItemStack stack, int x, int y, int size, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16.0F, size / 16.0F, 0.75F);
        g.renderItem(stack, 0, 0);
        g.renderItemDecorations(font, stack, 0, 0);
        g.pose().popPose();
        if (PaladiumGui.inside(mouseX, mouseY, x, y, size, size)) hovered = stack;
    }

    /** One black line for each level, grey until it is reached. */
    private void levels(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int left = x + LIST_X, top = y + LIST_Y, now = Job.levelOf(JobsClient.experience(job));
        PaladiumGui.label(g, Component.translatable("job.repalamod." + job.id()), x + 38, y + 47, job.color);
        g.fill(left + LIST_W - 78, y + 37, left + LIST_W, y + 51, 0xFF323137);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.column.level"), left, y + 65, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.column.gain"), left + 55, y + 65, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.craft"), left + 132, y + 65, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.use"), left + 246, y + 65, PaladiumGui.WHITE);
        boolean inside = PaladiumGui.inside(mouseX, mouseY, left, top, LIST_W, LIST_H);
        int overX = inside ? mouseX : -1;
        PaladiumGui.clip(g, left, top, LIST_W, LIST_H);
        for (int i = (int) scroll / ROW; i < levels.size() && i * ROW - scroll < LIST_H; i++) {
            int level = levels.get(i), row = Math.round(top + i * ROW - scroll);
            boolean after = level > Job.levelOfStep(Job.STEPS), reached = now >= level;
            g.fill(left, row, left + LIST_W - 8, row + ROW - 1, reached ? 0xFF050506 : 0xFF17161B);
            PaladiumGui.tinted(g, "lucky/hexagon", left + 6, row + 2, 15, 17, reached ? job.color : LOCKED);
            PaladiumGui.tinted(g, "lucky/hexagon", left + 7, row + 3, 13, 15, reached ? 0x050506 : 0x17161B);
            String number = after ? "+" : String.valueOf(level);
            PaladiumWidgets.small(g, Component.literal(number), left + 13.7F - font.width(number) * 0.35F, row + 8, 0.7F, reached ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            if (after) {
                PaladiumWidgets.small(g, Component.translatable("screen.repalamod.jobs.endless." + (Profiles.current().is(Toggle.JOB_ENDLESS_GIFTS) ? "on" : "off")), left + 55, row + 8, 0.6F, 0xFFC8C8D0);
                continue;
            }
            int at = left + 55;
            if (Profiles.current().is(Toggle.ECONOMY)) {
                money(g, JobTable.money(level), at, row + 7, overX, mouseY);
                at += 16;
            }
            for (ItemStack gift : JobTable.gifts(job, level)) {
                item(g, gift, at, row + 4, 13, overX, mouseY);
                at += 16;
            }
            List<ItemStack> unlocks = unlocks(level);
            unlocked(g, unlocks, left + 132, row, overX, mouseY);
            unlocked(g, unlocks, left + 246, row, overX, mouseY);
        }
        g.disableScissor();
        bar(g, left + LIST_W - 4, top, levels.size() * ROW);
    }

    /** As many as the column holds: the small ones take two lines. */
    private void unlocked(GuiGraphics g, List<ItemStack> stacks, int x, int row, int mouseX, int mouseY) {
        boolean small = stacks.size() > 6;
        int size = small ? 9 : 13, pitch = small ? 10 : 16, across = small ? 10 : 6;
        for (int i = 0; i < Math.min(stacks.size(), small ? 20 : 6); i++) item(g, stacks.get(i), x + i % across * pitch, row + (small ? 1 + i / across * 10 : 4), size, mouseX, mouseY);
    }

    /** Two columns: what is done, its experience, and the levels between which it pays. */
    private void sources(GuiGraphics g, int x, int y) {
        int step = Job.step(Job.levelOf(JobsClient.experience(job))), w = (LIST_W - 12) / 2, left = x + LIST_X, top = y + LIST_Y;
        PaladiumGui.label(g, Component.translatable("job.repalamod." + job.id()), x + 38, y + 47, job.color);
        PaladiumWidgets.small(g, Component.translatable("job.repalamod." + job.id() + ".info"), left, y + 62, 0.75F, 0xFFC8C8D0);
        List<JobSources.Source> all = all();
        PaladiumGui.clip(g, left, top, LIST_W, LIST_H);
        for (int i = (int) scroll / SOURCE_ROW * 2; i < all.size() && i / 2 * SOURCE_ROW - scroll < LIST_H; i++) {
            JobSources.Source source = all.get(i);
            int cell = left + i % 2 * (w + 2), row = Math.round(top + i / 2 * SOURCE_ROW - scroll);
            boolean open = source.open(step);
            g.fill(cell, row, cell + w, row + SOURCE_ROW - 1, open ? 0xFF050506 : 0xFF17161B);
            g.renderItem(source.stack(), cell + 1, row);
            Component gain = Component.literal("+" + source.experience() + " XP"), name = source.name();
            float right = cell + w - 3 - font.width(gain) * 0.75F;
            PaladiumWidgets.small(g, gain, right, row + 5, 0.75F, open ? job.color : PaladiumGui.MUTED);
            PaladiumWidgets.small(g, name, cell + 19, row + 2, Math.min(0.75F, (right - cell - 22) / font.width(name)), open ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            int from = Job.levelOfStep(source.from());
            Component range = source.to() == Job.STEPS ? Component.translatable("screen.repalamod.jobs.from", from) : Component.translatable("screen.repalamod.jobs.between", from, Job.levelOfStep(source.to() + 1) - 1);
            PaladiumWidgets.small(g, range, cell + 19, row + 9, 0.6F, open ? PaladiumGui.GREEN : step < source.from() ? PaladiumGui.RED : PaladiumGui.MUTED);
        }
        g.disableScissor();
        bar(g, left + LIST_W - 4, top, (all.size() + 1) / 2 * SOURCE_ROW);
    }

    private List<JobSources.Source> all() {
        return JobSources.ALL.stream().filter(source -> source.job() == job).toList();
    }

    // --- Lists --------------------------------------------------------------------------------------------------------

    private int length() {
        return view == View.LEVELS ? levels.size() * ROW : view == View.SOURCES ? (all().size() + 1) / 2 * SOURCE_ROW : 0;
    }

    private float limit(float wanted) {
        return Mth.clamp(wanted, 0, Math.max(0, length() - LIST_H));
    }

    private static int thumb(int length) {
        return Math.max(14, LIST_H * LIST_H / length);
    }

    private void bar(GuiGraphics g, int x, int y, int length) {
        if (length <= LIST_H) return;
        int thumb = thumb(length), top = Math.round((LIST_H - thumb) * scroll / (length - LIST_H));
        g.fill(x + 1, y, x + 3, y + LIST_H, 0xFF413736);
        g.fill(x, y + top, x + 4, y + top + thumb, 0xFF9E9E9E);
    }

    private void drag(int y, double mouseY) {
        int length = length();
        if (length > LIST_H) goal = limit((float) ((mouseY - y - LIST_Y - thumb(length) / 2.0) / (LIST_H - thumb(length)) * (length - LIST_H)));
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        goal = limit(goal + way * 2 * (view == View.LEVELS ? ROW : SOURCE_ROW));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!dragged) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        drag(top(), mouseY / fit());
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragged = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        switch (view) {
            case HOME -> {
                if (Profiles.current().is(Toggle.JOB_TOKENS) && overToken(x, y, mouseX, mouseY)) {
                    minecraft.setScreen(new JobTokensScreen());
                    return true;
                }
                int at = jobAt(x, y, mouseX, mouseY);
                if (at >= 0) {
                    minecraft.setScreen(new JobsScreen(View.JOB, Job.values()[at]));
                    return true;
                }
                if (!Profiles.current().is(Toggle.QUESTS)) return false;
                for (int i = 0; i < 3; i++) {
                    if (!PaladiumGui.inside(mouseX, mouseY, x + 24 + i * (QUEST_W + 4), y + QUEST_Y, QUEST_W, QUEST_H)) continue;
                    // one click takes the reward, and shows the quests when there is none to take
                    if (!QuestScreen.take(i)) minecraft.setScreen(new QuestScreen());
                    return true;
                }
            }
            case JOB -> {
                boolean how = overHow(x, y, mouseX, mouseY);
                if (!how && !PaladiumGui.inside(mouseX, mouseY, x + RIGHT, y + 200, RIGHT_W, 16)) return false;
                minecraft.setScreen(new JobsScreen(how ? View.SOURCES : View.LEVELS, job));
                return true;
            }
            case LEVELS, SOURCES -> {
                if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X + LIST_W - 7, y + LIST_Y, 10, LIST_H)) return false;
                dragged = true;
                drag(y, mouseY);
                return true;
            }
        }
        return false;
    }
}
