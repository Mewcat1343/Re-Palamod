package net.mew.repalamod.client.wood;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.wood.ModBoatEntity;
import net.mew.repalamod.content.wood.ModChestBoatEntity;
import net.mew.repalamod.material.Joinery;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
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

import java.util.List;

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
        event.registerBlockEntityRenderer(MachineRegistry.HANGING_SIGN.get(), HangingSignRenderer::new);
        event.registerEntityRenderer(ModEntities.BOAT.get(), Boats::new);
        event.registerEntityRenderer(ModEntities.CHEST_BOAT.get(), ChestBoats::new);
    }

    private static class Boats extends BoatRenderer {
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
            return RepalamodMod.id("textures/entity/boat/" + (boat instanceof ModBoatEntity ours ? ours.wood() : boat instanceof ModChestBoatEntity ours ? ours.wood() : "maple") + ".png");
        }
    }

    /** Our boat, then the chest of the vanilla one, taken from its own texture. */
    private static final class ChestBoats extends Boats {
        private static final ResourceLocation VANILLA = new ResourceLocation("textures/entity/chest_boat/oak.png");
        private final ListModel<Boat> chest;
        private boolean drawingChest;

        private ChestBoats(EntityRendererProvider.Context context) {
            super(context);
            ModelPart root = context.bakeLayer(ModelLayers.createChestBoatModelName(Boat.Type.OAK));
            List<ModelPart> parts = List.of(root.getChild("chest_bottom"), root.getChild("chest_lid"), root.getChild("chest_lock"));
            chest = new ListModel<>() {
                @Override
                public Iterable<ModelPart> parts() {
                    return parts;
                }

                @Override
                public void setupAnim(Boat boat, float swing, float amount, float age, float yaw, float pitch) {}
            };
        }

        @Override
        public void render(Boat boat, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(boat, yaw, partialTick, pose, buffers, light);
            drawingChest = true;
            super.render(boat, yaw, partialTick, pose, buffers, light);
            drawingChest = false;
        }

        @Override
        public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
            return drawingChest ? Pair.of(VANILLA, chest) : super.getModelWithLocation(boat);
        }

        /** The name is drawn with the boat. */
        @Override
        protected boolean shouldShowName(Boat boat) {
            return !drawingChest && super.shouldShowName(boat);
        }
    }
}
