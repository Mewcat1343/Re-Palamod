package net.mew.repalamod.client.gadget;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.gadget.Radios;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** One button for each song, and one for silence. */
public class AdminRadioScreen extends Screen implements InterfaceSize.Sized {
    private static final int WIDTH = 220, ROW = 20, TOP = 40;
    private final int height = TOP + (Radios.SONGS.size() + 1) * ROW + 10;
    private int left, top;

    public AdminRadioScreen() {
        super(Component.translatable("item.repalamod.admin_radio"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (super.height - height) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        PaladiumGui.frame(g, left, top, WIDTH, height);
        g.renderItem(ModItems.ADMIN_RADIO.get().getDefaultInstance(), left + 10, top + 11);
        PaladiumGui.title(g, title, left + 32, top + 13, WIDTH - 60);
        PaladiumGui.closeButton(g, left + WIDTH - 20, top + 8, PaladiumGui.inside(mouseX, mouseY, left + WIDTH - 20, top + 8, 12, 12));
        for (int i = 0; i <= Radios.SONGS.size(); i++) {
            boolean stop = i == Radios.SONGS.size();
            Component text = stop ? Component.translatable("gui.repalamod.radio.stop") : Component.translatable(Radios.SONGS.get(i).title());
            PaladiumWidgets.button(g, text, left + 10, top + TOP + i * ROW, WIDTH - 20, ROW - 4, mouseX, mouseY, true, stop ? PaladiumWidgets.Look.GRAY : PaladiumWidgets.Look.RED);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (PaladiumGui.inside(mouseX, mouseY, left + WIDTH - 20, top + 8, 12, 12)) {
            onClose();
            return true;
        }
        for (int i = 0; i <= Radios.SONGS.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, left + 10, top + TOP + i * ROW, WIDTH - 20, ROW - 4)) continue;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            RepalamodMod.PACKET_HANDLER.sendToServer(new Radios.Play(i == Radios.SONGS.size() ? -1 : i));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            Radios.onOpen = () -> net.minecraft.client.Minecraft.getInstance().setScreen(new AdminRadioScreen());
        }
    }

    @Override
    public int windowWidth() {
        return WIDTH;
    }

    @Override
    public int windowHeight() {
        return height;
    }
}
