package net.mew.repalamod.client.spear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mew.repalamod.content.spear.SpearEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** The picture of the item, its point ahead. */
public class SpearRenderer extends EntityRenderer<SpearEntity> {
    private static final float SCALE = 1.6F, POINT_ANGLE = 45.0F;
    private final ItemRenderer items;

    public SpearRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(SpearEntity spear, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, spear.yRotO, spear.getYRot()) - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, spear.xRotO, spear.getXRot()) - POINT_ANGLE));
        pose.scale(SCALE, SCALE, SCALE);
        items.renderStatic(spear.spear(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, spear.level(), spear.getId());
        pose.popPose();
        super.render(spear, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SpearEntity spear) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
