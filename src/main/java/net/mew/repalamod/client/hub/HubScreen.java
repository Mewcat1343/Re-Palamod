package net.mew.repalamod.client.hub;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.job.JobsClient;
import net.mew.repalamod.client.job.JobsScreen;
import net.mew.repalamod.content.hub.Hub;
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

import java.util.List;
import java.util.stream.Stream;

/** A page of the menu: the window, its title, the tabs on the left and the last answer of the server at the bottom. */
public abstract class HubScreen extends Screen {
    protected static final int WIDTH = 330, HEIGHT = 214;
    private static final int TAB = 26;
    private static Page last = Page.JOBS;
    private final Page page;
    protected Component message = CommonComponents.EMPTY;

    protected HubScreen(Page page) {
        super(Component.translatable("screen.repalamod." + page.name().toLowerCase()));
        this.page = page;
        last = page;
    }

    private static List<Page> pages() {
        return Stream.of(Page.values()).filter(page -> page.in(Profiles.current())).toList();
    }

    /** The page seen last, or the first of those the world allows. Null when it allows none. */
    public static Screen first() {
        List<Page> pages = pages();
        return pages.isEmpty() ? null : of(pages.contains(last) ? last : pages.get(0));
    }

    private static Screen of(Page page) {
        return switch (page) {
            case JOBS -> new JobsScreen();
            case FACTION -> new FactionScreen();
            case SHOP -> new ShopScreen();
            case MARKET -> new MarketScreen();
            case QUESTS -> new QuestScreen();
            case PASS -> new PassScreen();
            case RANKING -> new RankingScreen();
            case CLICKER -> new ClickerScreen();
            case GUIDE -> new GuideScreen();
        };
    }

    /** From one tab to the next: closer when there are many. */
    private static int pitch() {
        return Math.min(TAB + 4, (HEIGHT - 20) / pages().size());
    }

    protected void ask(Action action, String text, long first, long second) {
        RepalamodMod.PACKET_HANDLER.sendToServer(new Ask(page, action, text, first, second));
    }

    protected static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    protected int left() {
        return (width - WIDTH) / 2 + TAB / 2;
    }

    protected int top() {
        return Math.max(0, (height - HEIGHT) / 2);
    }

    /** Between the title and the message. */
    protected abstract void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick);

    /** True when the click was for something. */
    protected abstract boolean press(int x, int y, double mouseX, double mouseY);

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left(), y = top();
        List<Page> pages = pages();
        for (int i = 0; i < pages.size(); i++) {
            boolean chosen = pages.get(i) == page, over = overTab(i, mouseX, mouseY);
            int tab = y + 14 + i * pitch(), high = pitch() - 2;
            g.fill(x - TAB - 1, tab, x - 1, tab + high, chosen ? PaladiumGui.BACKGROUND : PaladiumGui.PANEL);
            PaladiumGui.outline(g, x - TAB - 1, tab, TAB, high, chosen ? PaladiumGui.RED : over ? PaladiumGui.WHITE : PaladiumGui.EDGE);
            g.renderItem(Hub.icon(pages.get(i)), x - TAB + 4, tab + (high - 16) / 2);
        }
        PaladiumGui.frame(g, x, y, WIDTH, HEIGHT);
        PaladiumGui.title(g, title, x + 21, y + 15, 150);
        PaladiumGui.closeButton(g, x + WIDTH - 27, y + 17, overClose(mouseX, mouseY));
        content(g, x, y, mouseX, mouseY, partialTick);
        if (message.getString().length() > 0) g.drawCenteredString(font, font.plainSubstrByWidth(message.getString(), WIDTH - 30), x + WIDTH / 2, y + HEIGHT - 19, message.getStyle().getColor() == null ? PaladiumGui.WHITE : message.getStyle().getColor().getValue());
        super.render(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < pages.size(); i++) if (overTab(i, mouseX, mouseY)) g.renderTooltip(font, Component.translatable("screen.repalamod." + pages.get(i).name().toLowerCase()), mouseX, mouseY);
    }

    private boolean overTab(int i, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, left() - TAB - 1, top() + 14 + i * pitch(), TAB, pitch() - 2);
    }

    private boolean overClose(double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, left() + WIDTH - 27, top() + 17, PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE);
    }

    protected static void button(GuiGraphics g, Component text, int x, int y, int w, int h, int mouseX, int mouseY, boolean active) {
        boolean over = PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, !active ? PaladiumGui.DIM : over ? 0xFFFF5341 : PaladiumGui.RED);
        g.fill(x, y + h - 2, x + w, y + h, !active ? PaladiumGui.SLOT : PaladiumGui.DARK_RED);
        float scale = Math.min(1.0F, (w - 6) / (float) Math.max(1, PaladiumGui.labelWidth(text)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + h / 2.0F - 1, 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.centeredLabel(g, text, 0, -0.5F, active ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        g.pose().popPose();
    }

    /** The money of the player, on the right of the title. */
    protected void money(GuiGraphics g, long money, int x, int y) {
        Component text = net.mew.repalamod.content.economy.Economy.text(money);
        g.drawString(font, text, x + WIDTH - 36 - font.width(text), y + 18, PaladiumGui.GREEN, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        List<Page> pages = pages();
        for (int i = 0; i < pages.size(); i++) {
            if (!overTab(i, mouseX, mouseY) || pages.get(i) == page) continue;
            click();
            minecraft.setScreen(of(pages.get(i)));
            return true;
        }
        if (overClose(mouseX, mouseY)) {
            click();
            onClose();
            return true;
        }
        if (press(left(), top(), mouseX, mouseY)) {
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
}
