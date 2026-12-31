package net.mew.repalamod.client.golem;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.content.golem.GolemItems;
import net.mew.repalamod.content.golem.Golems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Writes a name in the renamer held in the hand; it is kept when the window closes. */
public class RenamerScreen extends HubScreen {
    private static final int W = 230, H = 96;
    private String name;
    private EditBox field;

    public RenamerScreen(String name) {
        super(null, W, H);
        this.name = name;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("item.repalamod.guardian_renamer");
    }

    @Override
    protected void init() {
        field = new EditBox(font, left() + 27, top() + 45, W - 54, 10, getTitle());
        field.setBordered(false);
        field.setMaxLength(GolemItems.MAX_NAME);
        field.setValue(name);
        field.setResponder(text -> name = text);
        addRenderableWidget(field);
        setInitialFocus(field);
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y, W, H);
        PaladiumGui.title(g, getTitle(), x + 21, y + 15, 160);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        PaladiumWidgets.box(g, x + 21, y + 40, W - 42, 18, PaladiumGui.WHITE);
        PaladiumWidgets.fitted(g, Component.translatable("golem.repalamod.rename"), x + 21, y + 68, W - 42, PaladiumGui.MUTED);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != GLFW.GLFW_KEY_ENTER && key != GLFW.GLFW_KEY_KP_ENTER) return super.keyPressed(key, scan, modifiers);
        onClose();
        return true;
    }

    @Override
    public void removed() {
        RepalamodMod.PACKET_HANDLER.sendToServer(new Golems.Ask(Golems.Action.RENAME, 0, 0, 0, name));
    }
}
