package net.mew.repalamod.client.lucky;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.lucky.LuckyBlock;
import net.mew.repalamod.content.lucky.LuckyEvent;
import net.mew.repalamod.content.lucky.LuckyOpenings;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The slot machine of a lucky block, laid out as on Paladium: three reels, the name of the event, and the block on the right. */
public class LuckyScreen extends Screen implements InterfaceSize.Sized {
    private static final int WIDTH = 250, HEIGHT = 214, SIDE_WIDTH = 95, SIDE_HEIGHT = 130, GAP = 10;
    private static final int REELS_WIDTH = 210, REELS_HEIGHT = 113, ICON = 30, PITCH = 35;
    private static final int BUTTON_WIDTH = 70, BUTTON_HEIGHT = 16;
    private final BlockPos pos;
    private final Random random = new Random();
    private final List<List<LuckyEvent>> reels = new ArrayList<>();
    @Nullable
    private LuckyEvent event;
    /** Ticks since the reels started. */
    private int age;
    private boolean pressed, done;
    private final int[] lastTick = new int[3];

    public LuckyScreen(BlockPos pos) {
        super(Component.translatable("screen.repalamod.lucky"));
        this.pos = pos;
    }

    @Nullable
    private LuckyBlock block() {
        return minecraft != null && minecraft.level != null && minecraft.level.getBlockState(pos).getBlock() instanceof LuckyBlock block ? block : null;
    }

    /** The server has drawn: the reels turn, each longer than the one before, and stop on the same picture. */
    void roll(LuckyOpenings.Drawn drawn) {
        LuckyBlock block = block();
        if (block == null || !drawn.pos().equals(pos) || event != null) return;
        LuckyPool pool = block.pool();
        List<LuckyEvent> among = pool.happening(Profiles.current());
        event = pool.events().get(Mth.clamp(drawn.event(), 0, pool.events().size() - 1));
        reels.clear();
        for (int reel = 0; reel < 3; reel++) {
            List<LuckyEvent> strip = new ArrayList<>();
            for (int i = 0; i < 26 + reel * 9; i++) strip.add(among.get(random.nextInt(among.size())));
            strip.set(strip.size() - 3, event);
            reels.add(strip);
        }
        age = 0;
    }

    private boolean rolling() {
        return event != null && age < LuckyOpenings.ROLL_TICKS;
    }

    /** Which picture is in the middle of a reel, with its fraction. */
    private float turned(int reel, float partialTick) {
        float time = Mth.clamp((age + partialTick) / (LuckyOpenings.ROLL_TICKS * (0.62F + 0.19F * reel)), 0.0F, 1.0F);
        float left = 1.0F - time;
        return 1 + (reels.get(reel).size() - 4) * (1.0F - left * left * left);
    }

    @Override
    public void tick() {
        // broken by someone, or gone with its event
        if (block() == null) {
            done = true;
            minecraft.setScreen(null);
            return;
        }
        if (event == null) return;
        age++;
        if (rolling()) {
            for (int reel = 0; reel < 3; reel++) {
                int now = (int) turned(reel, 0);
                if (now != lastTick[reel] && age % 2 == 0) play(SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F + reel * 0.2F);
                lastTick[reel] = now;
            }
        } else if (age == LuckyOpenings.ROLL_TICKS) play(event.tone() == LuckyEvent.Tone.BAD ? SoundEvents.NOTE_BLOCK_DIDGERIDOO.value() : SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F);
        else if (age >= LuckyOpenings.ROLL_TICKS + LuckyOpenings.SHOWN_TICKS) onClose();
    }

    private void play(SoundEvent sound, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    private int left() {
        return (width - WIDTH - GAP - SIDE_WIDTH) / 2;
    }

    private int top() {
        return Math.max(0, (height - HEIGHT) / 2);
    }

    private int buttonX() {
        return left() + (WIDTH - BUTTON_WIDTH) / 2;
    }

    private int buttonY() {
        return top() + HEIGHT - 15 - BUTTON_HEIGHT;
    }

    private int sideX() {
        return left() + WIDTH + GAP;
    }

    private int sideY() {
        return top() + (HEIGHT - SIDE_HEIGHT) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        LuckyBlock block = block();
        if (block == null) return;
        int x = left(), y = top();
        PaladiumGui.frame(g, x, y, WIDTH, HEIGHT);
        PaladiumGui.title(g, title, x + (WIDTH - Math.min(180, PaladiumGui.titleWidth(title))) / 2.0F, y + 14, 180);
        PaladiumGui.closeButton(g, x + WIDTH - 25, y + 14, overClose(mouseX, mouseY));
        PaladiumGui.centeredLabel(g, block.getName(), x + WIDTH / 2.0F, y + 33, PaladiumGui.MUTED);
        reels(g, x + (WIDTH - REELS_WIDTH) / 2, y + 42, partialTick);
        g.fill(x + 12, y + 159, x + WIDTH - 12, y + 179, 0x55000000);
        Component line = event == null ? Component.translatable("screen.repalamod.lucky.ready") : rolling() ? Component.literal("...") : event.name();
        fitted(g, line, x + WIDTH / 2.0F, y + 167, WIDTH - 34, event == null || rolling() ? PaladiumGui.MUTED : LuckyClient.color(event));
        if (event != null && !rolling()) {
            float left = 1.0F - (age + partialTick - LuckyOpenings.ROLL_TICKS) / LuckyOpenings.SHOWN_TICKS;
            g.fill(x + 12, y + 178, x + 12 + Math.round((WIDTH - 24) * Mth.clamp(left, 0, 1)), y + 179, PaladiumGui.RED);
        }
        PaladiumWidgets.button(g, Component.translatable("screen.repalamod.lucky." + (event == null ? "open" : "skip")), buttonX(), buttonY(), BUTTON_WIDTH, BUTTON_HEIGHT, mouseX, mouseY, event != null || !pressed);

        PaladiumGui.frame(g, sideX(), sideY(), SIDE_WIDTH, SIDE_HEIGHT);
        g.pose().pushPose();
        g.pose().translate(sideX() + SIDE_WIDTH / 2.0F - 28, sideY() + 24, 0);
        g.pose().scale(3.5F, 3.5F, 1.0F);
        g.renderItem(new ItemStack(block), 0, 0);
        g.pose().popPose();
        PaladiumWidgets.button(g, Component.translatable("screen.repalamod.lucky_stats"), sideX() + 12, sideY() + SIDE_HEIGHT - 31, SIDE_WIDTH - 24, BUTTON_HEIGHT, mouseX, mouseY, event == null);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void fitted(GuiGraphics g, Component text, float centerX, float y, int most, int color) {
        float scale = Math.min(1.0F, most / (float) Math.max(1, PaladiumGui.labelWidth(text)));
        g.pose().pushPose();
        g.pose().translate(centerX, y + 3 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.centeredLabel(g, text, 0, 0, color);
        g.pose().popPose();
    }

    private void reels(GuiGraphics g, int x, int y, float partialTick) {
        PaladiumGui.sprite(g, "lucky/reels", x, y, REELS_WIDTH, REELS_HEIGHT);
        PaladiumGui.clip(g, x + 10, y + 2, REELS_WIDTH - 20, REELS_HEIGHT - 4);
        for (int reel = 0; reel < 3; reel++) {
            int left = x + REELS_WIDTH / 2 - ICON / 2 + (reel - 1) * 62, middle = y + (REELS_HEIGHT - ICON) / 2;
            float at = event == null ? 1 : turned(reel, partialTick);
            for (int i = Mth.floor(at) - 2; i <= Mth.floor(at) + 3; i++) {
                float top = middle - (i - at) * PITCH;
                if (event == null) {
                    if (i >= 0 && i <= 2) PaladiumGui.sprite(g, "lucky/unknown", left + 4, Math.round(top) + 5, 22, 20);
                } else if (i >= 0 && i < reels.get(reel).size()) LuckyClient.icon(g, reels.get(reel).get(i), left, top, ICON);
            }
        }
        g.disableScissor();
        // the reels are round: they darken towards the edges
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fillGradient(x + 22, y + 2, x + REELS_WIDTH - 22, y + 38, 0xC01E1D23, 0x001E1D23);
        g.fillGradient(x + 22, y + REELS_HEIGHT - 38, x + REELS_WIDTH - 22, y + REELS_HEIGHT - 2, 0x001E1D23, 0xC01E1D23);
        g.pose().popPose();
    }

    private boolean overClose(double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, left() + WIDTH - 25, top() + 14, PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        if (overClose(mouseX, mouseY)) {
            play(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
            onClose();
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, buttonX(), buttonY(), BUTTON_WIDTH, BUTTON_HEIGHT)) {
            play(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
            if (event == null) {
                if (!pressed) RepalamodMod.PACKET_HANDLER.sendToServer(new LuckyOpenings.Press(pos, true));
                pressed = true;
            } else if (rolling()) age = LuckyOpenings.ROLL_TICKS - 1;
            else onClose();
            return true;
        }
        if (event == null && PaladiumGui.inside(mouseX, mouseY, sideX() + 12, sideY() + SIDE_HEIGHT - 31, SIDE_WIDTH - 24, BUTTON_HEIGHT)) {
            play(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
            LuckyBlock block = block();
            minecraft.setScreen(new LuckyStatsScreen(this, block == null ? null : block.pool()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Closing does not avoid the event: it only makes it happen at once. */
    @Override
    public void removed() {
        if (event != null && !done) RepalamodMod.PACKET_HANDLER.sendToServer(new LuckyOpenings.Press(pos, false));
        done = true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public int windowWidth() {
        return WIDTH + GAP + SIDE_WIDTH;
    }

    @Override
    public int windowHeight() {
        return HEIGHT;
    }
}
