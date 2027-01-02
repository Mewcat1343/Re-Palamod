package net.mew.repalamod.client.gadget;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.gadget.ChunkAnalysis;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Three columns: the ores of the chunk, its useful blocks and its containers. The wheel goes down a column that is too long. */
public class ChunkAnalyserScreen extends Screen implements InterfaceSize.Sized {
    private static final int WIDTH = 340, HEIGHT = 206, TOP = 54, ROW = 18, ROWS = 8, COLUMN = 106;
    private static final String[] KEYS = {"ores", "useful", "containers"};
    private final List<List<ChunkAnalysis.Line>> columns;
    private final int[] first = new int[3];
    private int left, top;

    public ChunkAnalyserScreen(ChunkAnalysis analysis) {
        super(Component.translatable("item.repalamod.chunk_analyser"));
        columns = List.of(analysis.ores(), analysis.useful(), analysis.containers());
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    private int column(int index) {
        return left + 9 + index * (COLUMN + 2);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        PaladiumGui.frame(g, left, top, WIDTH, HEIGHT);
        g.renderItem(ModItems.CHUNK_ANALYSER.get().getDefaultInstance(), left + 10, top + 11);
        PaladiumGui.title(g, title, left + 32, top + 13, WIDTH - 60);
        PaladiumGui.closeButton(g, left + WIDTH - 20, top + 8, PaladiumGui.inside(mouseX, mouseY, left + WIDTH - 20, top + 8, 12, 12));
        ItemStack over = ItemStack.EMPTY;
        for (int i = 0; i < 3; i++) {
            int x = column(i);
            List<ChunkAnalysis.Line> lines = columns.get(i);
            g.fill(x, top + 38, x + COLUMN, top + TOP + ROWS * ROW + 2, 0xFF17171C);
            g.drawString(font, Component.translatable("gui.repalamod.chunk_analyser." + KEYS[i]), x + 5, top + 42, 0xFFF2701D, false);
            if (lines.isEmpty()) g.drawString(font, Component.translatable("gui.repalamod.chunk_analyser.nothing"), x + 5, top + TOP + 5, 0xFF8B8B93, false);
            for (int row = 0; row < ROWS && first[i] + row < lines.size(); row++) {
                ChunkAnalysis.Line line = lines.get(first[i] + row);
                int y = top + TOP + row * ROW;
                ItemStack stack = new ItemStack(line.item());
                String count = String.valueOf(line.count());
                g.renderItem(stack, x + 3, y + 1);
                g.drawString(font, count, x + COLUMN - 7 - font.width(count), y + 5, 0xFFFFFFFF, false);
                g.drawString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), COLUMN - 34 - font.width(count)), x + 22, y + 5, 0xFFC8C8D0, false);
                if (PaladiumGui.inside(mouseX, mouseY, x, y, COLUMN, ROW)) over = stack;
            }
            if (lines.size() > ROWS) {
                int track = ROWS * ROW, bar = Math.max(10, track * ROWS / lines.size());
                int y = top + TOP + (track - bar) * first[i] / (lines.size() - ROWS);
                g.fill(x + COLUMN - 3, y, x + COLUMN - 1, y + bar, 0xFFF2701D);
            }
        }
        if (!over.isEmpty()) g.renderTooltip(font, over.getHoverName(), mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        for (int i = 0; i < 3; i++) {
            if (mouseX < column(i) || mouseX >= column(i) + COLUMN) continue;
            first[i] = Math.max(0, Math.min(columns.get(i).size() - ROWS, first[i] - (int) Math.signum(delta)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!PaladiumGui.inside(mouseX, mouseY, left + WIDTH - 20, top + 8, 12, 12)) return super.mouseClicked(mouseX, mouseY, button);
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public int windowWidth() {
        return WIDTH;
    }

    @Override
    public int windowHeight() {
        return HEIGHT;
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            ChunkAnalysis.onOpen = analysis -> net.minecraft.client.Minecraft.getInstance().setScreen(new ChunkAnalyserScreen(analysis));
        }
    }
}
