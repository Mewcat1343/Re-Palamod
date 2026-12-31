package net.mew.repalamod.client.wood;

import com.mojang.datafixers.util.Pair;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.wood.ModBoatEntity;
import net.mew.repalamod.material.Joinery;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The vanilla models of signs and boats with our textures. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WoodRenderers {
    private WoodRenderers() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ModBlocks.JOINERY.forEach(wood -> Sheets.addWoodType(wood.type())));
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MachineRegistry.SIGN.get(), SignRenderer::new);
        event.registerEntityRenderer(ModEntities.BOAT.get(), Boats::new);
    }

    private static final class Boats extends BoatRenderer {
        private final BoatModel model;

        private Boats(EntityRendererProvider.Context context) {
            super(context, false);
            model = new BoatModel(context.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.OAK)));
        }

        @Override
        public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
            return Pair.of(texture(boat), model);
        }

        @Override
        public ResourceLocation getTextureLocation(Boat boat) {
            return texture(boat);
        }

        private static ResourceLocation texture(Boat boat) {
            return RepalamodMod.id("textures/entity/boat/" + (boat instanceof ModBoatEntity ours ? ours.wood() : "maple") + ".png");
        }
    }
}
