package net.mew.repalamod.client.cave;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.cave.CaveArmorItem;
import net.mew.repalamod.content.cave.CaveHazards;
import net.mew.repalamod.content.cave.Stratum;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** The name of a stratum when the player walks in, and how long the mask or the suit will last. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CaveHud {
    /** In milliseconds. */
    private static final int SHOWN = 5000, FADE = 500, FORGET = 60_000;
    private static final int W = 240, H = 25;
    @Nullable
    private static Stratum last;
    private static long since, seen;

    private CaveHud() {}

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("caves", CaveHud::render);
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.options.hideGui) return;
        Stratum stratum = CaveHazards.around(player);
        long now = Util.getMillis();
        if (stratum != null) {
            // a step outside does not call the title again
            if (stratum != last || now - seen > FORGET) since = now;
            last = stratum;
            seen = now;
        }
        if (last != null && now - since < SHOWN) title(g, player, last, now - since, width);
        if (stratum != null && !stratum.gear().isEmpty()) supplies(g, player, stratum, width, height);
    }

    private static boolean deadly(Stratum stratum) {
        return !stratum.gear().isEmpty() && Profiles.current().is(Toggle.CAVE_HAZARDS);
    }

    private static void title(GuiGraphics g, LocalPlayer player, Stratum stratum, float age, int width) {
        float shown = Math.min(1, Math.min(age, SHOWN - age) / FADE);
        int x = (width - W) / 2, y = Math.round(28 - (1 - shown) * 80), h = deadly(stratum) ? 66 : 54;
        g.fill(x - 4, y - 4, x + W + 4, y + h, 0xE0000000 | PaladiumGui.BACKGROUND & 0xFFFFFF);
        PaladiumGui.outline(g, x - 4, y - 4, W + 8, h + 4, PaladiumGui.EDGE);
        PaladiumGui.sprite(g, "cave/" + stratum.id(), x, y, W, H);
        g.fill(x, y + H, x + W, y + H + 2, stratum.color);
        PaladiumGui.centeredLabel(g, Component.translatable("cave.repalamod.fallendor"), width / 2.0F, y + 32, PaladiumGui.MUTED);
        g.drawCenteredString(Minecraft.getInstance().font, stratum.title(), width / 2, y + 40, stratum.color);
        if (!deadly(stratum)) return;
        boolean ready = CaveHazards.equipped(player, stratum);
        PaladiumGui.centeredLabel(g, Component.translatable("cave.repalamod." + (ready ? "ready" : "needs." + stratum.id())), width / 2.0F, y + 55, ready ? PaladiumGui.GREEN : PaladiumGui.RED);
    }

    /** Beside the hotbar: what is left in the mask, and the spares in the bags. */
    private static void supplies(GuiGraphics g, LocalPlayer player, Stratum stratum, int width, int height) {
        if (!deadly(stratum) || player.isCreative() || player.isSpectator()) return;
        boolean worn = CaveHazards.equipped(player, stratum);
        ItemStack supply = new ItemStack(stratum.supply());
        int left = worn ? CaveArmorItem.charge(player.getItemBySlot(EquipmentSlot.HEAD)) : 0, spare = player.getInventory().countItem(supply.getItem()), x = width / 2 + 96, y = height - 22;
        int color = left > 30 ? PaladiumGui.WHITE : PaladiumGui.RED;
        g.fill(x, y, x + 72, y + 22, 0xD0000000 | PaladiumGui.BACKGROUND & 0xFFFFFF);
        PaladiumGui.outline(g, x, y, 72, 22, left > 30 ? PaladiumGui.EDGE : PaladiumGui.RED);
        g.renderItem(supply, x + 3, y + 3);
        g.renderItemDecorations(Minecraft.getInstance().font, supply, x + 3, y + 3, spare == 1 ? "1" : spare > 0 ? String.valueOf(spare) : "0");
        g.drawString(Minecraft.getInstance().font, worn ? CaveArmorItem.time(left) : "-:--", x + 25, y + 4, color);
        g.fill(x + 25, y + 15, x + 67, y + 17, 0xFF26262C);
        g.fill(x + 25, y + 15, x + 25 + 42 * left / CaveArmorItem.CHARGE, y + 17, stratum.color);
    }
}
