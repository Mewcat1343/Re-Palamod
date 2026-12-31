package net.mew.repalamod.client.lucky;

import com.mojang.blaze3d.systems.RenderSystem;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.lucky.LuckyEvent;
import net.mew.repalamod.content.lucky.LuckyOpenings;
import net.mew.repalamod.content.lucky.LuckyStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Hands the answers of the server to the screens of the lucky blocks. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LuckyClient {
    private LuckyClient() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        LuckyOpenings.onShow = message -> Minecraft.getInstance().setScreen(new LuckyScreen(message.pos()));
        LuckyOpenings.onDrawn = message -> {
            if (Minecraft.getInstance().screen instanceof LuckyScreen screen) screen.roll(message);
            // closed before the answer: the event happens at once
            else RepalamodMod.PACKET_HANDLER.sendToServer(new LuckyOpenings.Press(message.pos(), false));
        };
        LuckyStats.onView = LuckyStatsScreen::receive;
    }

    /** Picture of an event in a square of {@code size} pixels. */
    public static void icon(GuiGraphics g, LuckyEvent event, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16.0F, size / 16.0F, 1);
        if (event.icon() == null) {
            RenderSystem.enableBlend();
            g.blit(event.picture(), 0, 0, 16, 16, 0, 0, 1, 1, 1, 1);
        } else g.renderItem(event.iconStack(), 0, 0);
        g.pose().popPose();
    }

    public static int color(LuckyEvent event) {
        return switch (event.tone()) {
            case GOOD -> PaladiumGui.GREEN;
            case NEUTRAL -> PaladiumGui.WHITE;
            case BAD -> PaladiumGui.RED;
        };
    }
}
