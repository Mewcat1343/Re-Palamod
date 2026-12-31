package net.mew.repalamod.client.effect;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the effects of the mod change for the player who has them: the view and the keys. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class EffectClient {
    private EffectClient() {}

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.UPSIDE_DOWN.get())) event.setRoll(event.getRoll() + 180.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKeys(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        if (event.getEntity().hasEffect(ModEffects.PARALYSIS.get())) {
            input.forwardImpulse = input.leftImpulse = 0;
            input.jumping = false;
            return;
        }
        if (event.getEntity().hasEffect(ModEffects.INVERSION.get())) {
            input.forwardImpulse = -input.forwardImpulse;
            input.leftImpulse = -input.leftImpulse;
            boolean jump = input.jumping;
            input.jumping = input.shiftKeyDown;
            input.shiftKeyDown = jump;
        }
        if (event.getEntity().hasEffect(ModEffects.BUNNY.get())) input.jumping = true;
    }

    /** The others are not told what the player wears: see EffectEvents. */
    @SubscribeEvent
    public static void onPlayer(RenderPlayerEvent.Pre event) {
        if (event.getEntity().hasEffect(ModEffects.TRUE_INVISIBILITY.get())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.TRUE_INVISIBILITY.get())) event.setCanceled(true);
    }
}
