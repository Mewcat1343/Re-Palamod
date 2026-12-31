package net.mew.repalamod.client.mount;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.mount.MountData;
import net.mew.repalamod.content.mount.MountKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** What the windows of the mounts share: portraits, hexagons and skills. */
final class MountPictures {
    private static final int HEX_W = 42, HEX_H = 52;

    private MountPictures() {}

    static void portrait(GuiGraphics g, MountKind kind, String horn, int x, int y, int size) {
        PaladiumGui.sprite(g, "mount/portrait_" + kind.id() + (kind == MountKind.DANCAROK && !horn.isEmpty() ? "_" + horn : ""), x, y, size, size);
    }

    /** An hexagon of Paladium with a number in it; it fills from below. */
    private static void hexagon(GuiGraphics g, String name, String text, String under, float part, int x, int y, int color) {
        PaladiumGui.sprite(g, "mount/hex_" + name + "_empty", x, y, HEX_W, HEX_H);
        PaladiumGui.tintedUp(g, "mount/hex_" + name + "_fill", x, y, HEX_W, HEX_H, part, 0xFFFFFFFF);
        PaladiumGui.centeredLabel(g, Component.literal(text), x + HEX_W / 2.0F, y + 25, color);
        if (!under.isEmpty()) PaladiumGui.centeredLabel(g, Component.literal(under), x + HEX_W / 2.0F, y + 34, PaladiumGui.MUTED);
    }

    static void hexagons(GuiGraphics g, MountData mount, int x, int y, int step) {
        int level = mount.level();
        hexagon(g, "lvl", String.valueOf(level), "/ " + MountData.MAX_LEVEL, level / (float) MountData.MAX_LEVEL, x, y, 0xFFFFD101);
        hexagon(g, "xp", String.valueOf(mount.xp - MountData.step(level)), level == MountData.MAX_LEVEL ? "" : "/ " + (MountData.step(level + 1) - MountData.step(level)), mount.progress(), x + step, y, 0xFF5ED42A);
        hexagon(g, "hp", String.valueOf(Math.round(mount.health)), "/ " + Math.round(mount.maxHealth()), mount.health / mount.maxHealth(), x + 2 * step, y, 0xFFFF3B3B);
    }

    static void food(GuiGraphics g, MountData mount, int x, int y, int w) {
        float part = mount.food / (float) MountData.MAX_FOOD;
        int color = part > 0.5F ? 0xFF5ED42A : part > 0.25F ? 0xFFFFC122 : PaladiumGui.RED;
        g.fill(x, y, x + w, y + 9, 0xFF26262C);
        g.fill(x, y, x + Math.round(w * part), y + 9, color);
        PaladiumGui.centeredLabel(g, Component.literal(mount.food + " / " + MountData.MAX_FOOD), x + w / 2.0F, y + 2, PaladiumGui.WHITE);
        PaladiumGui.sprite(g, "mount/state_" + (part > 0.75F ? 100 : part > 0.5F ? 75 : part > 0.25F ? 50 : 25), x + w + 4, y - 1, 11, 11);
    }

    /** Skills of a kind: what the Tedarok learns later is grey until then. */
    static void skills(GuiGraphics g, MountData mount, int x, int y, int w) {
        List<Component> lines = new ArrayList<>();
        String key = "mount.repalamod.skill." + mount.kind.id() + ".";
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable(key + i));
        lines.add(Component.translatable("mount.repalamod.skill.slots", mount.slots()));
        for (int i = 0; i < lines.size(); i++) {
            boolean known = mount.kind != MountKind.TEDAROK || i != 2 || mount.level() >= 50;
            g.fill(x + 2, y + i * 11 + 2, x + 5, y + i * 11 + 5, known ? mount.kind.color : PaladiumGui.MUTED);
            PaladiumWidgets.fitted(g, lines.get(i), x + 10, y + i * 11, w - 10, known ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        }
    }
}
