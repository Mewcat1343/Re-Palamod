package net.mew.repalamod.client.dynamite;

import net.mew.repalamod.client.grapple.GrappleRenderer;
import net.mew.repalamod.client.explosive.ModTntRenderer;
import net.mew.repalamod.content.arrow.ModArrowEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.resources.ResourceLocation;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DynamiteClientRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DYNAMITE.get(), DynamiteRenderer::new);
        event.registerBlockEntityRenderer(MachineRegistry.SPAWNER.get(), context -> {
            SpawnerRenderer vanilla = new SpawnerRenderer(context);
            return vanilla::render;
        });
        event.registerEntityRenderer(ModEntities.GLUEBALL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.GEODE.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.VOLLEY_BALL.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.6F, false));
        event.registerEntityRenderer(ModEntities.TNT.get(), ModTntRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAPPLE.get(), GrappleRenderer::new);
        event.registerEntityRenderer(ModEntities.ARROW.get(), context -> new ArrowRenderer<>(context) {
            @Override
            public ResourceLocation getTextureLocation(ModArrowEntity arrow) {
                return TippableArrowRenderer.NORMAL_ARROW_LOCATION;
            }
        });
    }
}
