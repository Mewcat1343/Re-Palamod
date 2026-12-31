package net.mew.repalamod.client.pet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.pet.PetEntity;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class PetRenderer extends MobRenderer<PetEntity, PetModel> {
    private static final ModelLayerLocation SNAIL = new ModelLayerLocation(RepalamodMod.id("snail"), "main"), CRAB = new ModelLayerLocation(RepalamodMod.id("crab"), "main");

    public PetRenderer(EntityRendererProvider.Context context, PetModel model) {
        super(context, model, 0.35F);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SNAIL, PetModel.Snail::create);
        event.registerLayerDefinition(CRAB, PetModel.Crab::create);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SNAIL.get(), context -> new PetRenderer(context, new PetModel.Snail(context.bakeLayer(SNAIL))));
        event.registerEntityRenderer(ModEntities.CRAB.get(), context -> new PetRenderer(context, new PetModel.Crab(context.bakeLayer(CRAB))));
    }

    /** A pet of level 10 is a third bigger than a wild one. */
    @Override
    protected void scale(PetEntity pet, PoseStack pose, float partialTick) {
        float scale = 0.85F + 0.03F * pet.petLevel();
        pose.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(PetEntity pet) {
        return RepalamodMod.id("textures/entity/pet/" + pet.species().id() + ".png");
    }
}
