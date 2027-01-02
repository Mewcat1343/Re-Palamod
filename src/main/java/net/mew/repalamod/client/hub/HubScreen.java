package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.job.JobsClient;
import net.mew.repalamod.client.job.JobsScreen;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** One window of the menus: its frame, the way back to the main menu and the last answer of the server at the bottom. */
public abstract class HubScreen extends Screen implements InterfaceSize.Sized {
    protected static final int WIDTH = 330, HEIGHT = 214;
    @Nullable
    private final Page page;
    protected final int windowWidth, windowHeight;
    protected Component message = CommonComponents.EMPTY;

    protected HubScreen(Page page) {
        this(page, WIDTH, HEIGHT);
    }

    protected HubScreen(@Nullable Page page, int windowWidth, int windowHeight) {
        super(Component.translatable("screen.repalamod." + (page == null ? "menu" : page.name().toLowerCase(Locale.ROOT))));
        this.page = page;
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
    }

    /** The window of a page. Null when the world does not allow it. */
    @Nullable
    public static Screen of(Page page) {
        if (!page.in(Profiles.current())) return null;
        return switch (page) {
            case JOBS -> new JobsScreen();
            case FACTION -> new FactionScreen();
            case SHOP -> new ShopScreen();
            case MARKET -> new MarketScreen();
            case QUESTS -> new QuestScreen();
            case PASS -> new PassScreen();
            case RANKING -> new RankingScreen();
            case TRIXIUM -> new TrixiumScreen();
            case ALIGNMENT -> new AlignmentScreen();
            case CLICKER -> new ClickerScreen();
            case GUIDE -> new GuideScreen();
        };
    }

    protected void ask(Action action, String text, long first, long second) {
        RepalamodMod.PACKET_HANDLER.sendToServer(new Ask(page, action, text, first, second));
    }

    protected static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Smaller than one when the window does not fit in the game. */
    protected float fit() {
        return Math.min(1.0F, Math.min(width / (windowWidth + 6.0F), height / (windowHeight + 4.0F)));
    }

    protected int left() {
        return Math.round((width / fit() - windowWidth) / 2);
    }

    protected int top() {
        return Math.max(0, Math.round((height / fit() - windowHeight) / 2));
    }

    /** Opened from another window of the same page: an arrow goes back to it, in place of the house. */
    protected boolean isInner() {
        return false;
    }

    protected Screen before() {
        return new MenuScreen();
    }

    /** Between the frame and the message. */
    protected abstract void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick);

    /** True when the click was for something. */
    protected abstract boolean press(int x, int y, double mouseX, double mouseY);

    protected void wheel(double mouseX, double mouseY, int way) {}

    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y, windowWidth, windowHeight);
        PaladiumGui.title(g, title, x + 21, y + 15, 180);
    }

    /** The corner of the button that closes, from the one of the window. The home button is on its left. */
    protected int closeX() {
        return windowWidth - 27;
    }

    protected int closeY() {
        return 17;
    }

    @Override
    public final void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        float fit = fit();
        int x = left(), y = top(), atX = (int) (mouseX / fit), atY = (int) (mouseY / fit);
        g.pose().pushPose();
        g.pose().scale(fit, fit, 1);
        frame(g, x, y);
        PaladiumGui.closeButton(g, x + closeX(), y + closeY(), over(x, y, closeX(), atX, atY));
        if (page != null) PaladiumGui.sprite(g, (isInner() ? "back" : "home") + (over(x, y, closeX() - 13, atX, atY) ? "_hover" : ""), x + closeX() - 13, y + closeY(), PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE);
        content(g, x, y, atX, atY, partialTick);
        if (!message.getString().isEmpty()) {
            Component text = Component.literal(font.plainSubstrByWidth(message.getString(), windowWidth - 30)).withStyle(message.getStyle());
            int w = font.width(text) + 12, at = y + windowHeight - 9;
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            PaladiumWidgets.box(g, x + (windowWidth - w) / 2, at, w, 13, PaladiumGui.EDGE);
            g.drawCenteredString(font, text, x + windowWidth / 2, at + 3, message.getStyle().getColor() == null ? PaladiumGui.WHITE : message.getStyle().getColor().getValue());
            g.pose().popPose();
        }
        super.render(g, atX, atY, partialTick);
        g.pose().popPose();
    }

    private boolean over(int x, int y, int buttonX, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + buttonX, y + closeY(), PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE);
    }

    protected static void button(GuiGraphics g, Component text, int x, int y, int w, int h, int mouseX, int mouseY, boolean active) {
        PaladiumWidgets.button(g, text, x, y, w, h, mouseX, mouseY, active);
    }

    /** A click of the right button or of the wheel. */
    protected boolean other(int x, int y, double mouseX, double mouseY) {
        return false;
    }

    @Override
    public final boolean mouseClicked(double screenX, double screenY, int button) {
        double mouseX = screenX / fit(), mouseY = screenY / fit();
        int x = left(), y = top();
        if (button != 0) return other(x, y, mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
        if (over(x, y, closeX(), mouseX, mouseY)) {
            click();
            onClose();
            return true;
        }
        if (page != null && over(x, y, closeX() - 13, mouseX, mouseY)) {
            click();
            minecraft.setScreen(before());
            return true;
        }
        if (press(x, y, mouseX, mouseY)) {
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public final boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        wheel(mouseX / fit(), mouseY / fit(), -(int) Math.signum(amount));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // the key is a letter: it closes nothing while a name is typed
        if (getFocused() instanceof EditBox box && box.isFocused() || !JobsClient.KEY.matches(key, scan)) return super.keyPressed(key, scan, modifiers);
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public int windowWidth() {
        return windowWidth;
    }

    @Override
    public int windowHeight() {
        return windowHeight;
    }
}
