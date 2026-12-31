package net.mew.repalamod.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.bedrock.BedrockModel;
import net.mew.repalamod.client.bedrock.ShownBlockRenderer;
import net.mew.repalamod.content.mount.BarnBlock;
import net.mew.repalamod.content.mount.MountData;
import net.mew.repalamod.content.mount.MountKind;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

import java.util.Random;

/** The manager, and its mounts in small: each walks around a place of its own on the hay. */
public final class BarnRenderer implements BlockEntityRenderer<BarnBlock.Entity> {
    private static final float SIZE = 0.24F;
    private final ShownBlockRenderer<BarnBlock.Entity> manager;

    public BarnRenderer(BlockEntityRendererProvider.Context context) {
        manager = new ShownBlockRenderer<>(context);
    }

    @Override
    public void render(BarnBlock.Entity stable, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        manager.render(stable, partialTick, pose, buffers, light, overlay);
        if (stable.side() == 0 || stable.getLevel() == null) return;
        float time = stable.ticks(partialTick);
        int over = LevelRenderer.getLightColor(stable.getLevel(), stable.getBlockPos().above());
        for (MountData mount : stable.mounts()) {
            Random random = new Random(mount.id.hashCode());
            float circle = 0.25F + 0.3F * random.nextFloat(), margin = circle + 0.35F, room = stable.side() - 2 * margin;
            float x = stable.corner().getX() + margin + random.nextFloat() * room, z = stable.corner().getZ() + margin + random.nextFloat() * room;
            // walks for a while, then rests
            float beat = (time + random.nextInt(400)) / 200.0F, turn = (int) beat + Math.min(1, beat % 1 * 2);
            boolean walks = beat % 1 < 0.5F && mount.care == 0;
            float angle = turn * (1.5F + random.nextFloat());
            pose.pushPose();
            pose.translate(x + Mth.sin(angle) * circle, 0, z + Mth.cos(angle) * circle);
            pose.mulPose(Axis.YP.rotation(angle - Mth.HALF_PI));
            pose.scale(SIZE, SIZE, SIZE);
            String name = "mount/" + mount.kind.id(), animation = !walks ? "idle" : mount.kind == MountKind.DANCAROK ? "walking" : "walk";
            BedrockModel.of(name).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RepalamodMod.id("textures/entity/" + name + ".png"))), animation, time / 20.0F, over, OverlayTexture.NO_OVERLAY, 1.0F);
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(BarnBlock.Entity stable) {
        return true;
    }
}
