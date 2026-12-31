package net.mew.repalamod.client.explosive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.mew.repalamod.content.explosive.ModTntEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The block itself, blinking, and swelling just before it explodes. */
public class ModTntRenderer extends EntityRenderer<ModTntEntity> {
    private final BlockRenderDispatcher blocks;

    public ModTntRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(ModTntEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0F, 0.5F, 0.0F);
        int fuse = entity.getFuse();
        float left = fuse - partialTick + 1.0F;
        if (left < 10.0F) {
            float swell = Mth.clamp(1.0F - left / 10.0F, 0.0F, 1.0F);
            float scale = 1.0F + swell * swell * swell * 0.3F;
            pose.scale(scale, scale, scale);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.translate(-0.5F, -0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        TntMinecartRenderer.renderWhiteSolidBlock(blocks, entity.block(), pose, buffer, light, fuse / 5 % 2 == 0);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ModTntEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
