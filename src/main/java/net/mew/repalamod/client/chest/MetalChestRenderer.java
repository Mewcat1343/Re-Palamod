package net.mew.repalamod.client.chest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.chest.MetalChestBlock;
import net.mew.repalamod.content.chest.MetalChestBlockEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The textures are those of the old game, whose chest was modelled upside down: this one is too. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class MetalChestRenderer implements BlockEntityRenderer<MetalChestBlockEntity> {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(RepalamodMod.id("metal_chest"), "main");
    private final ModelPart lid, lock, bottom;

    public MetalChestRenderer(EntityModelSet models) {
        ModelPart root = models.bakeLayer(LAYER);
        lid = root.getChild("lid");
        lock = root.getChild("lock");
        bottom = root.getChild("bottom");
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, MetalChestRenderer::layer);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MachineRegistry.METAL_CHEST.get(), MetalChestRenderer::create);
    }

    private static MetalChestRenderer create(BlockEntityRendererProvider.Context context) {
        return new MetalChestRenderer(context.getModelSet());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 0).addBox(0, -5, -14, 14, 5, 14), PartPose.offset(1, 7, 15));
        mesh.getRoot().addOrReplaceChild("lock", CubeListBuilder.create().texOffs(0, 0).addBox(-1, -2, -15, 2, 4, 1), PartPose.offset(8, 7, 15));
        mesh.getRoot().addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 19).addBox(0, 0, 0, 14, 10, 14), PartPose.offset(1, 6, 1));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(MetalChestBlockEntity chest, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(chest.getBlockState().getBlock(), chest.getBlockState().getValue(MetalChestBlock.FACING).toYRot(), chest.getOpenNess(partialTick), pose, buffers, light, overlay);
    }

    void draw(Block block, float yaw, float open, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ResourceLocation texture = RepalamodMod.id("textures/entity/chest/" + BuiltInRegistries.BLOCK.getKey(block).getPath() + ".png");
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutout(texture));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.scale(1.0F, -1.0F, -1.0F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        float closed = 1.0F - open;
        lid.xRot = -(1.0F - closed * closed * closed) * (float) Math.PI / 2.0F;
        lock.xRot = lid.xRot;
        lid.render(pose, buffer, light, overlay);
        lock.render(pose, buffer, light, overlay);
        bottom.render(pose, buffer, light, overlay);
        pose.popPose();
    }
}
