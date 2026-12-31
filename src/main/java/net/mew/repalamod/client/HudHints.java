package net.mew.repalamod.client;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.grinder.GrinderBlueprint;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.machine.TankBlock;
import net.mew.repalamod.content.machine.TankBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Small panels on the screen of the game: what is in the tank in sight, and what the keys do with the plan of a grinder. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HudHints {
    /** Above the hotbar, the hearts and the messages. */
    private static final int BOTTOM = 72, LINE = 11;

    private HudHints() {}

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("hints", HudHints::render);
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.options.hideGui) return;
        List<Component> lines = new ArrayList<>(GrinderBlueprint.hints());
        if (minecraft.hitResult instanceof BlockHitResult hit && minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof TankBlockEntity tank
                && tank.getBlockState().getBlock() instanceof TankBlock block) lines.add(block.content(tank.tank().getFluid()));
        if (!lines.isEmpty()) panel(g, lines, width / 2, height - BOTTOM - lines.size() * LINE);
    }

    private static void panel(GuiGraphics g, List<Component> lines, int centerX, int y) {
        var font = Minecraft.getInstance().font;
        int w = lines.stream().mapToInt(font::width).max().orElse(0) + 14, h = lines.size() * LINE + 7, x = centerX - w / 2;
        g.fill(x, y, x + w, y + h, 0xD0000000 | PaladiumGui.BACKGROUND & 0xFFFFFF);
        PaladiumGui.outline(g, x, y, w, h, PaladiumGui.EDGE);
        g.fill(x, y, x + 2, y + h, PaladiumGui.RED);
        for (int i = 0; i < lines.size(); i++) g.drawCenteredString(font, lines.get(i), centerX + 1, y + 5 + i * LINE, 0xFFFFFFFF);
    }
}
