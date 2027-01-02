package net.mew.repalamod.client.hub;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.hub.Hub.Page;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/** The words that open one window each, as on the server: /menu, /adminshop, /market, /jobs... */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class MenuCommands {
    private static final Map<String, Page> WORDS = Map.of("adminshop", Page.SHOP, "market", Page.MARKET, "jobs", Page.JOBS, "quests", Page.QUESTS, "pass", Page.PASS,
            "ranking", Page.RANKING, "clicker", Page.CLICKER, "trixium", Page.TRIXIUM, "alignment", Page.ALIGNMENT, "guide", Page.GUIDE);

    private MenuCommands() {}

    @SubscribeEvent
    public static void onCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("menu").executes(context -> open(new MenuScreen())));
        WORDS.forEach((word, page) -> event.getDispatcher().register(Commands.literal(word).executes(context -> {
            Screen screen = HubScreen.of(page);
            if (screen != null) return open(screen);
            context.getSource().sendFailure(Component.translatable("message.repalamod.disabled"));
            return 0;
        })));
    }

    /** One moment later: the chat closes the open screen after the command. */
    private static int open(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.tell(() -> minecraft.setScreen(screen));
        return 1;
    }
}
