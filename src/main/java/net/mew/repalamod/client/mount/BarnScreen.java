package net.mew.repalamod.client.mount;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.content.mount.BarnBlock;
import net.mew.repalamod.content.mount.MountData;
import net.mew.repalamod.content.mount.Mounts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;

/** The mounts of a stable on the left, the chosen one in the middle, the equipped one on the right. */
public class BarnScreen extends HubScreen {
    private static final int W = 420, H = 240, LIST = 112, ROW = 20, ROWS = 7, LIST_Y = 40, CARD = 128, CARD_Y = 36, CARD_H = 184;
    private static final int[] CARDS = {140, 276};
    private final BlockPos pos;
    private String chosen = "";
    private int first;

    public BarnScreen(BlockPos pos) {
        super(null, W, H);
        this.pos = pos;
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y, W, H);
        PaladiumGui.title(g, Component.translatable("screen.repalamod.stable"), x + 21, y + 15, 180);
    }

    @Nullable
    private BarnBlock.Entity stable() {
        return minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof BarnBlock.Entity stable ? stable : null;
    }

    private List<MountData> mounts() {
        BarnBlock.Entity stable = stable();
        return stable == null ? List.of() : stable.mounts();
    }

    /** The first one until another is clicked. */
    @Nullable
    private MountData chosen() {
        List<MountData> mounts = mounts();
        for (MountData mount : mounts) if (mount.id.toString().equals(chosen)) return mount;
        return mounts.isEmpty() ? null : mounts.get(0);
    }

    @Override
    public void tick() {
        if (stable() == null || minecraft.player.distanceToSqr(pos.getCenter()) > 100) onClose();
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        BarnBlock.Entity stable = stable();
        if (stable == null) return;
        List<MountData> mounts = mounts();
        MountData chosen = chosen();
        first = Math.max(0, Math.min(first, mounts.size() - ROWS));
        for (int i = first; i < Math.min(mounts.size(), first + ROWS); i++) {
            MountData mount = mounts.get(i);
            int row = y + LIST_Y + (i - first) * ROW;
            PaladiumWidgets.row(g, x + 18, row, LIST - 6, ROW - 2, mount == chosen || PaladiumGui.inside(mouseX, mouseY, x + 18, row, LIST - 6, ROW - 2));
            PaladiumGui.sprite(g, "mount/icon_" + mount.kind.id(), x + 21, row + 3, 12, 12);
            PaladiumWidgets.fitted(g, mount.title(), x + 37, row + 6, 58, PaladiumGui.WHITE);
            String level = String.valueOf(mount.level());
            PaladiumGui.label(g, Component.literal(level), x + LIST + 7 - PaladiumGui.labelWidth(Component.literal(level)), row + 6, 0xFFFFD101);
        }
        PaladiumWidgets.scrollBar(g, x + LIST + 15, y + LIST_Y, ROWS * ROW - 2, first, ROWS, mounts.size());
        PaladiumWidgets.button(g, Component.translatable("mount.repalamod.stable.add"), x + 18, y + 184, LIST - 6, 18, mouseX, mouseY, mounts.size() < BarnBlock.room(stable.side()));
        PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.stable.count", mounts.size(), BarnBlock.room(stable.side())), x + 18 + (LIST - 6) / 2.0F, y + 208, PaladiumGui.MUTED);
        card(g, chosen, false, x + CARDS[0], y + CARD_Y, mouseX, mouseY);
        card(g, MountClient.mount, true, x + CARDS[1], y + CARD_Y, mouseX, mouseY);
    }

    private void card(GuiGraphics g, @Nullable MountData mount, boolean equipped, int x, int y, int mouseX, int mouseY) {
        g.fill(x, y, x + CARD, y + CARD_H, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x, y, CARD, CARD_H, mount == null ? PaladiumGui.EDGE : equipped ? PaladiumGui.RED : PaladiumGui.WHITE);
        PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.stable." + (equipped ? "yours" : "chosen")), x + CARD / 2.0F, y + 6, PaladiumGui.MUTED);
        if (mount == null) {
            PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.stable.nobody"), x + CARD / 2.0F, y + CARD_H / 2.0F, PaladiumGui.WHITE);
            return;
        }
        MountPictures.portrait(g, mount.kind, "", x + 30, y + 10, 68);
        PaladiumGui.centeredLabel(g, mount.title(), x + CARD / 2.0F, y + 76, mount.kind.color);
        MountPictures.hexagons(g, mount, x + 1, y + 86, 42);
        MountPictures.food(g, mount, x + 6, y + 143, CARD - 28);
        if (mount.care > 0) PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.stable.healing", mount.care / 1200, String.format("%02d", mount.care / 20 % 60)), x + CARD / 2.0F, y + 133 + 24, 0xFF5ED42A);
        else if (mount.wounded) PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.wounded"), x + CARD / 2.0F, y + 157, PaladiumGui.RED);
        String[] buttons = equipped ? new String[] {"store"} : new String[] {"equip", "feed", "heal", "take"};
        int w = (CARD - 8) / buttons.length;
        for (int i = 0; i < buttons.length; i++) {
            boolean active = !equipped && buttons[i].equals("equip") ? mount.care == 0 && MountClient.mount == null : !buttons[i].equals("take") || mount.care == 0;
            PaladiumWidgets.button(g, Component.translatable("mount.repalamod.stable." + buttons[i]), x + 4 + i * w, y + CARD_H - 18, w - 1, 14, mouseX, mouseY, active);
        }
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        List<MountData> mounts = mounts();
        for (int i = first; i < Math.min(mounts.size(), first + ROWS); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + 18, y + LIST_Y + (i - first) * ROW, LIST - 6, ROW - 2)) continue;
            chosen = mounts.get(i).id.toString();
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + 18, y + 184, LIST - 6, 18)) {
            MountClient.ask(Mounts.Action.STABLE_ADD, "", 0, pos);
            return true;
        }
        int bottom = y + CARD_Y + CARD_H - 18;
        if (MountClient.mount != null && PaladiumGui.inside(mouseX, mouseY, x + CARDS[1] + 4, bottom, CARD - 8, 14)) {
            MountClient.ask(Mounts.Action.STABLE_STORE, "", 0, pos);
            return true;
        }
        MountData mount = chosen();
        if (mount == null || !PaladiumGui.inside(mouseX, mouseY, x + CARDS[0] + 4, bottom, CARD - 8, 14)) return false;
        Mounts.Action action = switch ((int) (mouseX - x - CARDS[0] - 4) / ((CARD - 8) / 4)) {
            case 0 -> Mounts.Action.STABLE_EQUIP;
            case 1 -> Mounts.Action.STABLE_FEED;
            case 2 -> Mounts.Action.STABLE_HEAL;
            default -> Mounts.Action.STABLE_TAKE;
        };
        MountClient.ask(action, mount.id.toString(), hasShiftDown() ? 1 : 0, pos);
        return true;
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        first += way;
    }
}
