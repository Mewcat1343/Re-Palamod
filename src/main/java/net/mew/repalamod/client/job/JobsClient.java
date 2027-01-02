package net.mew.repalamod.client.job;

import com.mojang.blaze3d.platform.InputConstants;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.hub.MenuScreen;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.JobLocks;
import net.mew.repalamod.content.job.JobTable;
import net.mew.repalamod.content.job.JobTokens;
import net.mew.repalamod.content.job.Jobs;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** What the client knows of the jobs of its player: the key of the menu and the small bar after each gain. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class JobsClient {
    public static final KeyMapping KEY = new KeyMapping("key.repalamod.jobs", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.repalamod");
    private static final int SHOWN_MS = 3000, FADE_MS = 400, WIDTH = 124, HEIGHT = 30;

    private static int[] experience = new int[Job.values().length];
    private static List<JobTokens.Token> tokens = List.of();
    private static int lastJob, gained;
    private static long gainedAt = -SHOWN_MS;

    private JobsClient() {}

    static List<JobTokens.Token> tokens() {
        return tokens;
    }

    static int experience(Job job) {
        return experience[job.ordinal()];
    }

    private static void receive(Jobs.Sync message) {
        experience = message.experience();
        tokens = message.tokens();
        if (message.job() < 0) return;
        // gains that follow each other add up in the same bar
        gained = message.job() == lastJob && Util.getMillis() - gainedAt < SHOWN_MS ? gained + message.gained() : message.gained();
        lastJob = message.job();
        gainedAt = Util.getMillis();
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !KEY.consumeClick()) return;
        minecraft.setScreen(new MenuScreen());
    }

    /** The level an item asks for, green once it is reached. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTooltip(ItemTooltipEvent event) {
        JobTable.Lock lock = JobTable.lock(event.getItemStack().getItem());
        if (lock == null || lock.step() == 1 || !JobLocks.on() || event.getToolTip().isEmpty()) return;
        boolean open = event.getEntity() == null || JobLocks.missing(event.getEntity(), event.getItemStack()) == null;
        event.getToolTip().add(1, JobLocks.text(lock).withStyle(open ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static void renderGain(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        long age = Util.getMillis() - gainedAt;
        if (age >= SHOWN_MS || Minecraft.getInstance().options.hideGui) return;
        // slides in from the left edge, and back
        float shown = Math.min(1.0F, Math.min(age, SHOWN_MS - age) / (float) FADE_MS);
        int x = 4 - Math.round((WIDTH + 4) * (1.0F - shown) * (1.0F - shown)), y = 4;
        Job job = Job.values()[lastJob];
        g.fill(x, y, x + WIDTH, y + HEIGHT, 0xE0000000 | PaladiumGui.BACKGROUND & 0xFFFFFF);
        PaladiumGui.outline(g, x, y, WIDTH, HEIGHT, PaladiumGui.EDGE);
        g.renderItem(new ItemStack(job.icon.get()), x + 5, y + 7);
        PaladiumGui.label(g, Component.translatable("job.repalamod." + job.id()), x + 26, y + 6, PaladiumGui.WHITE);
        Component gain = Component.literal("+" + gained);
        PaladiumGui.label(g, gain, x + WIDTH - 6 - PaladiumGui.labelWidth(gain), y + 6, job.color);
        bar(g, job, x + 26, y + 18, WIDTH - 32);
    }

    static void bar(GuiGraphics g, Job job, int x, int y, int width) {
        g.fill(x, y, x + width, y + 6, PaladiumGui.SLOT);
        g.fill(x + 1, y + 1, x + 1 + Math.round((width - 2) * Job.progress(experience(job))), y + 5, job.color);
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
            Jobs.onSync = JobsClient::receive;
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("job_gain", JobsClient::renderGain);
        }
    }
}
