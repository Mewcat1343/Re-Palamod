package net.mew.repalamod.client.mount;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.content.mount.MountData;
import net.mew.repalamod.content.mount.MountEntity;
import net.mew.repalamod.content.mount.Mounts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** The equipped mount: its name, the experience it takes, its food, and the buttons to call it, feed it and open its bags. */
public class MountScreen extends HubScreen {
    private static final int W = 372, H = 226, LEFT = 22, FIELD = 150, SHARE_Y = 80, FOOD_Y = 112, BUTTON_Y = 190, BUTTON = 60;
    private EditBox name;
    private int share = -1;

    public MountScreen() {
        super(null, W, H);
        MountClient.ask(Mounts.Action.SHOW);
    }

    @Override
    public Component getTitle() {
        return Component.translatable("screen.repalamod.mount");
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y, W, H);
        PaladiumGui.title(g, getTitle(), x + 21, y + 15, 180);
    }

    @Override
    protected void init() {
        name = new EditBox(font, left() + LEFT + 5, top() + 53, FIELD - 10, 10, Component.empty());
        name.setBordered(false);
        name.setMaxLength(16);
        changed();
        addRenderableWidget(name);
    }

    /** After news of the server. */
    void changed() {
        if (name == null) return;
        name.visible = MountClient.mount != null;
        if (MountClient.mount != null && !name.isFocused()) name.setValue(MountClient.mount.title().getString());
    }

    private String horn() {
        return minecraft.player.getVehicle() instanceof MountEntity mount ? mount.horn() : "";
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        MountData mount = MountClient.mount;
        if (mount == null) {
            PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.none"), x + W / 2.0F, y + 96, PaladiumGui.WHITE);
            g.drawCenteredString(font, Component.translatable("mount.repalamod.none.how"), x + W / 2, y + 112, PaladiumGui.MUTED);
            return;
        }
        int left = x + LEFT;
        PaladiumGui.label(g, Component.translatable("mount.repalamod.field.name"), left, y + 40, PaladiumGui.MUTED);
        PaladiumWidgets.box(g, left, y + 48, FIELD, 18, name.isFocused() ? PaladiumGui.WHITE : PaladiumGui.EDGE);
        int shared = share >= 0 ? share : mount.shared;
        PaladiumGui.label(g, Component.translatable("mount.repalamod.field.shared", shared), left, y + SHARE_Y - 8, PaladiumGui.MUTED);
        g.fill(left, y + SHARE_Y + 3, left + FIELD, y + SHARE_Y + 7, 0xFF26262C);
        g.fill(left, y + SHARE_Y + 3, left + FIELD * shared / 100, y + SHARE_Y + 7, 0xFF5ED42A);
        int knob = left + (FIELD - 6) * shared / 100;
        g.fill(knob, y + SHARE_Y, knob + 6, y + SHARE_Y + 10, PaladiumGui.WHITE);
        PaladiumGui.sprite(g, "mount/food", left, y + FOOD_Y - 14, 11, 11);
        PaladiumGui.label(g, Component.translatable("mount.repalamod.field.food"), left + 15, y + FOOD_Y - 10, PaladiumGui.WHITE);
        MountPictures.food(g, mount, left, y + FOOD_Y, FIELD - 15);
        PaladiumGui.sprite(g, "mount/icon_stats", left, y + 127, 11, 11);
        PaladiumGui.label(g, Component.translatable("mount.repalamod.field.skills"), left + 15, y + 131, PaladiumGui.WHITE);
        MountPictures.skills(g, mount, left, y + 143, FIELD + 20);
        PaladiumWidgets.button(g, Component.translatable("mount.repalamod.button." + (MountClient.calling ? "calling" : MountClient.out ? "dismiss" : "call")), left, y + BUTTON_Y, BUTTON + 10, 18, mouseX, mouseY, !MountClient.calling);
        PaladiumWidgets.button(g, Component.translatable("mount.repalamod.button.feed"), left + 76, y + BUTTON_Y, BUTTON, 18, mouseX, mouseY, mount.food < MountData.MAX_FOOD);
        PaladiumWidgets.button(g, Component.translatable("mount.repalamod.button.bags"), left + 142, y + BUTTON_Y, BUTTON, 18, mouseX, mouseY, MountClient.out);

        int right = x + W - 160;
        MountPictures.hexagons(g, mount, right, y + 36, 48);
        PaladiumGui.sprite(g, "mount/icon_" + mount.kind.id(), right, y + 92, 14, 14);
        PaladiumGui.label(g, mount.kind.title(), right + 19, y + 97, mount.kind.color);
        MountPictures.portrait(g, mount.kind, horn(), right + 14, y + 96, 112);
        if (mount.wounded) PaladiumGui.centeredLabel(g, Component.translatable("mount.repalamod.wounded"), right + 70, y + 206, PaladiumGui.RED);
        if (PaladiumGui.inside(mouseX, mouseY, left + 76, y + BUTTON_Y, BUTTON, 18)) g.renderTooltip(font, Component.translatable("mount.repalamod.button.feed.info"), mouseX, mouseY);
    }

    private boolean slides(double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, left() + LEFT - 3, top() + SHARE_Y - 2, FIELD + 6, 14);
    }

    private void slide(double mouseX) {
        share = (int) Math.max(0, Math.min(100, Math.round((mouseX - left() - LEFT) * 100 / FIELD)));
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (MountClient.mount == null) return false;
        if (!PaladiumGui.inside(mouseX, mouseY, x + LEFT, y + 48, FIELD, 18)) rename();
        if (slides(mouseX, mouseY)) {
            slide(mouseX);
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + LEFT, y + BUTTON_Y, BUTTON + 10, 18) && !MountClient.calling) {
            MountClient.ask(Mounts.Action.CALL);
            // the player has to stand still: the window would only be in the way
            onClose();
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + LEFT + 76, y + BUTTON_Y, BUTTON, 18)) {
            MountClient.ask(Mounts.Action.FEED, "", hasShiftDown() ? 1 : 0, BlockPos.ZERO);
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + LEFT + 142, y + BUTTON_Y, BUTTON, 18) && MountClient.out) {
            MountClient.ask(Mounts.Action.INVENTORY);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double byX, double byY) {
        if (share < 0) return super.mouseDragged(mouseX, mouseY, button, byX, byY);
        slide(mouseX);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (share >= 0) {
            if (MountClient.mount != null) MountClient.mount.shared = share;
            MountClient.ask(Mounts.Action.SHARE, "", share, BlockPos.ZERO);
            share = -1;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void rename() {
        if (!name.isFocused()) return;
        setFocused(null);
        name.setFocused(false);
        if (MountClient.mount != null && !name.getValue().isBlank() && !name.getValue().equals(MountClient.mount.title().getString())) MountClient.ask(Mounts.Action.RENAME, name.getValue(), 0, BlockPos.ZERO);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (name.isFocused()) {
            if (key == 257 || key == 335) rename();
            else return super.keyPressed(key, scan, modifiers);
            return true;
        }
        if (MountClient.KEY.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        rename();
    }
}
