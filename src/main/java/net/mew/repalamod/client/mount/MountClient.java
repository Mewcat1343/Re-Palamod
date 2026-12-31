package net.mew.repalamod.client.mount;

import com.mojang.blaze3d.platform.InputConstants;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.mount.MountData;
import net.mew.repalamod.content.mount.MountEntity;
import net.mew.repalamod.content.mount.MountKind;
import net.mew.repalamod.content.mount.Mounts;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/** What the client knows of the mount of its player, and the keys that lead it. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class MountClient {
    public static final KeyMapping KEY = new KeyMapping("key.repalamod.mount", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.repalamod");
    @Nullable
    static MountData mount;
    static boolean out, calling;
    private static boolean digging;

    private MountClient() {}

    static void ask(Mounts.Action action, String text, int number, BlockPos pos) {
        RepalamodMod.PACKET_HANDLER.sendToServer(new Mounts.Ask(action, text, number, pos));
    }

    static void ask(Mounts.Action action) {
        ask(action, "", 0, BlockPos.ZERO);
    }

    private static void receive(Mounts.Sync sync) {
        mount = sync.mount().isEmpty() ? null : MountData.load(sync.mount());
        out = sync.out();
        calling = sync.calling();
        Minecraft minecraft = Minecraft.getInstance();
        if (sync.stable() != null) minecraft.setScreen(new BarnScreen(sync.stable()));
        else if (minecraft.screen instanceof MountScreen screen) screen.changed();
    }

    /** The mount under the player, led by them. */
    @Nullable
    private static MountEntity ridden() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.getControlledVehicle() instanceof MountEntity ridden ? ridden : null;
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !KEY.consumeClick() || !Profiles.current().is(Toggle.MOUNTS)) return;
        minecraft.setScreen(new MountScreen());
    }

    /** On a Dancarok, the key that uses digs. */
    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        MountEntity ridden = ridden();
        if (ridden == null || ridden.kind != MountKind.DANCAROK || !event.isUseItem()) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MountEntity ridden = ridden();
        Minecraft minecraft = Minecraft.getInstance();
        boolean now = ridden != null && ridden.kind == MountKind.DANCAROK && minecraft.screen == null && minecraft.options.keyUse.isDown();
        if (now == digging) return;
        digging = now;
        if (minecraft.getConnection() != null) ask(now ? Mounts.Action.DIG : Mounts.Action.REST);
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            Mounts.onSync = MountClient::receive;
            MountEntity.climbs = () -> Minecraft.getInstance().screen == null && Minecraft.getInstance().options.keyJump.isDown();
            MountEntity.dives = () -> Minecraft.getInstance().screen == null && Minecraft.getInstance().options.keySprint.isDown();
        }
    }
}
