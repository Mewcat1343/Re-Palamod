package net.mew.repalamod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.Details;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Says "Press [SHIFT] for more information" under the items that have a description, and shows it while the key is held. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class DetailsClient {
    /** Works in the screens only, so sneaking keeps the same key. */
    public static final KeyMapping KEY = new KeyMapping("key.repalamod.details", KeyConflictContext.GUI, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT, "key.categories.repalamod");
    private static final int WIDTH = 210;

    private DetailsClient() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals(RepalamodMod.MODID)) return;
        apply(stack, event.getToolTip(), held());
    }

    public static void apply(ItemStack stack, List<Component> lines, boolean held) {
        List<Component> details = new ArrayList<>();
        for (String end : List.of(".info", ".help")) {
            String key = stack.getDescriptionId() + end;
            if (I18n.exists(key)) details.add(Details.line(key));
        }
        int at = 1, own = details.size();
        for (int i = lines.size() - 1; i > 0; i--) {
            if (!Details.isLine(lines.get(i))) continue;
            details.add(own, lines.remove(i));
            at = i;
        }
        if (details.isEmpty()) return;
        at = Math.min(at, lines.size());
        if (!held) {
            lines.add(at, Component.translatable("tooltip.repalamod.details", Component.literal("[").append(keyName()).append("]").withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        List<Component> shown = new ArrayList<>();
        for (Component line : details) shown.addAll(wrapped(line));
        lines.addAll(at, shown);
    }

    /** Cuts a long text into lines, or the tooltip would run across the whole screen. */
    private static List<Component> wrapped(Component text) {
        List<Component> lines = new ArrayList<>();
        Minecraft.getInstance().font.getSplitter().splitLines(text, WIDTH, text.getStyle()).forEach(line -> {
            MutableComponent part = Component.empty();
            line.visit((style, words) -> {
                part.append(Component.literal(words).withStyle(style));
                return java.util.Optional.empty();
            }, text.getStyle());
            lines.add(part);
        });
        return lines;
    }

    /** "SHIFT" for either of the two, the name of the key for the others. */
    private static MutableComponent keyName() {
        int key = KEY.getKey().getValue();
        boolean shift = KEY.getKey().getType() == InputConstants.Type.KEYSYM && (key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_RIGHT_SHIFT);
        return shift ? Component.literal("SHIFT") : KEY.getTranslatedKeyMessage().copy();
    }

    /** Asked to the keyboard itself: a key mapping does not follow its key while a screen is open. */
    private static boolean held() {
        InputConstants.Key key = KEY.getKey();
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getValue() < 0 || !Minecraft.getInstance().isSameThread()) return false;
        return key.getType() == InputConstants.Type.MOUSE ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS : InputConstants.isKeyDown(window, key.getValue());
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
        }
    }
}
