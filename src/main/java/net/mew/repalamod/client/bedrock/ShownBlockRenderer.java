package net.mew.repalamod.client.bedrock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.Shown;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ShownBlockRenderer<T extends BlockEntity & Shown> implements BlockEntityRenderer<T> {
    private static final double LABEL_DISTANCE = 16;

    public ShownBlockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - entity.yaw()));
        BedrockModel.of(entity.model()).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RepalamodMod.id("textures/entity/" + entity.texture() + ".png"))), entity.animation(), Math.max(0, entity.ticks(partialTick)) / 20.0F, light, overlay, 1.0F);
        pose.popPose();
        Component label = entity.label();
        var camera = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!label.getString().isEmpty() && camera.camera != null && camera.camera.getPosition().distanceTo(entity.getBlockPos().getCenter()) < LABEL_DISTANCE) {
            Font font = Minecraft.getInstance().font;
            pose.translate(0, 1.5F, 0);
            pose.mulPose(camera.cameraOrientation());
            pose.scale(-0.025F, -0.025F, 0.025F);
            font.drawInBatch(label, -font.width(label) / 2.0F, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x60000000, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(T entity) {
        return entity.size() > 1;
    }
}
