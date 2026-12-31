package net.mew.repalamod.client.job;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.job.Job;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Level, progress and bonus of the four jobs. */
public class JobsScreen extends HubScreen {
    private static final int CARD_W = 141, CARD_H = 78, GAP = 8;

    public JobsScreen() {
        super(Hub.Page.JOBS);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        for (Job job : Job.values()) card(g, job, x + 20 + job.ordinal() % 2 * (CARD_W + GAP), y + 38 + job.ordinal() / 2 * (CARD_H + GAP), mouseX, mouseY);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        return false;
    }

    private void card(GuiGraphics g, Job job, int x, int y, int mouseX, int mouseY) {
        boolean over = PaladiumGui.inside(mouseX, mouseY, x, y, CARD_W, CARD_H);
        int experience = JobsClient.experience(job), level = Job.levelOf(experience);
        g.fill(x, y, x + CARD_W, y + CARD_H, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x, y, CARD_W, CARD_H, over ? job.color : PaladiumGui.EDGE);
        PaladiumGui.slot(g, x + 7, y + 7);
        g.renderItem(new ItemStack(job.icon.get()), x + 8, y + 8);
        PaladiumGui.label(g, Component.translatable("job.repalamod." + job.id()), x + 31, y + 8, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.jobs.level", level), x + 31, y + 19, job.color);
        JobsClient.bar(g, job, x + 7, y + 31, CARD_W - 14);

        g.pose().pushPose();
        g.pose().translate(x + 7, y + 41, 0);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        String count = level == Job.MAX_LEVEL ? Component.translatable("screen.repalamod.jobs.max").getString() : (experience - Job.total(level)) + " / " + (Job.total(level + 1) - Job.total(level)) + " XP";
        g.drawString(font, count, 0, 0, PaladiumGui.MUTED, false);
        // the bonus once there is one, else what the job asks for
        Component text = over || level == 1 ? Component.translatable("job.repalamod." + job.id() + ".info") : Component.translatable("job.repalamod." + job.id() + ".bonus", job.bonus(level));
        int line = 13;
        for (FormattedCharSequence part : font.split(text, Math.round((CARD_W - 14) / 0.75F))) {
            g.drawString(font, part, 0, line, over || level == 1 ? 0xFFC8C8D0 : PaladiumGui.WHITE, false);
            line += 10;
        }
        g.pose().popPose();
    }
}
