package net.mew.repalamod.client.dynamite;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.mew.repalamod.entity.DynamiteEntity;
import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.item.EndiumDynamiteItem;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class DynamiteRenderer extends EntityRenderer<DynamiteEntity> {

    private final ItemRenderer itemRenderer;
    private ItemStack dynamiteStack;

    public DynamiteRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(DynamiteEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        ItemStack stack = entity.getItem();
        if (!(stack.getItem() instanceof EndiumDynamiteItem)) {
            if (dynamiteStack == null) {
                dynamiteStack = new ItemStack(RepalamodModItems.DYNAMITE.get());
            }
            stack = dynamiteStack;
        }

        poseStack.pushPose();
        poseStack.scale(1.5F, 1.5F, 1.5F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, yaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DynamiteEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}