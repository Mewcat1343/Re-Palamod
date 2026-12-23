package net.mew.repalamod.client.dynamite;

import net.mew.repalamod.init.RepalamodModEntities;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DynamiteClientRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RepalamodModEntities.DYNAMITE.get(), DynamiteRenderer::new);
    }
}