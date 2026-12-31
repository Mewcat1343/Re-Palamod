package net.mew.repalamod.client.grapple;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.grapple.GrappleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The hook, or a knot of web, and a rope as thick as a finger up to the hand of its owner. */
public class GrappleRenderer extends EntityRenderer<GrappleEntity> {
    private static final ResourceLocation HOOK = RepalamodMod.id("textures/item/grappin_hook.png"), WEB = new ResourceLocation("textures/block/cobweb.png");
    private static final int PARTS = 16;
    private static final float HALF_WIDTH = 0.015F;

    public GrappleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GrappleEntity rope, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int hookLight) {
        if (!(rope.getOwner() instanceof Player player)) return;
        // the hook is inside a block: the light is that of the hand
        int light = entityRenderDispatcher.getPackedLightCoords(player, partialTick);
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(0.5F, 0.5F, 0.5F);
        VertexConsumer picture = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(rope)));
        PoseStack.Pose last = pose.last();
        float[][] corners = {{-0.5F, -0.5F, 0, 1}, {0.5F, -0.5F, 1, 1}, {0.5F, 0.5F, 1, 0}, {-0.5F, 0.5F, 0, 0}};
        for (float[] corner : corners) {
            picture.vertex(last.pose(), corner[0], corner[1], 0.0F).color(255, 255, 255, 255).uv(corner[2], corner[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(last.normal(), 0.0F, 1.0F, 0.0F).endVertex();
        }
        pose.popPose();

        Vec3 end = hand(player, partialTick).subtract(rope.getPosition(partialTick));
        VertexConsumer line = buffers.getBuffer(RenderType.leash());
        Matrix4f matrix = pose.last().pose();
        // a ribbon turned to the side of the rope, and a second one across it
        Vec3 side = end.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 across = end.cross(side).normalize();
        ribbon(line, matrix, end, side, rope, light);
        ribbon(buffers.getBuffer(RenderType.leash()), matrix, end, across, rope, light);
        super.render(rope, yaw, partialTick, pose, buffers, light);
    }

    private static void ribbon(VertexConsumer line, Matrix4f matrix, Vec3 end, Vec3 side, GrappleEntity rope, int light) {
        for (int part = 0; part <= PARTS; part++) {
            float t = part / (float) PARTS, sag = rope.isHooked() ? 0.0F : -0.6F * t * (1.0F - t);
            float shade = part % 2 == 0 ? 1.0F : 0.8F;
            float r = (rope.isWeb() ? 0.95F : 0.45F) * shade, g = (rope.isWeb() ? 0.95F : 0.3F) * shade, b = (rope.isWeb() ? 1.0F : 0.17F) * shade;
            float x = (float) end.x * t, y = (float) end.y * t + sag, z = (float) end.z * t;
            float dx = (float) side.x * HALF_WIDTH, dy = (float) side.y * HALF_WIDTH, dz = (float) side.z * HALF_WIDTH;
            line.vertex(matrix, x - dx, y - dy, z - dz).color(r, g, b, 1.0F).uv2(light).endVertex();
            line.vertex(matrix, x + dx, y + dy, z + dz).color(r, g, b, 1.0F).uv2(light).endVertex();
        }
    }

    private Vec3 hand(Player player, float partialTick) {
        int arm = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (player == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            float yaw = player.getViewYRot(partialTick) * Mth.DEG_TO_RAD, pitch = player.getViewXRot(partialTick);
            Vec3 look = Vec3.directionFromRotation(pitch, player.getViewYRot(partialTick)), down = Vec3.directionFromRotation(pitch + 90.0F, player.getViewYRot(partialTick));
            return player.getEyePosition(partialTick).add(look.scale(0.6D)).add(down.scale(0.25D)).add(-Mth.cos(yaw) * 0.35D * arm, 0.0D, -Mth.sin(yaw) * 0.35D * arm);
        }
        float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        return player.getPosition(partialTick).add(-Mth.cos(yaw) * 0.35D * arm - Mth.sin(yaw) * 0.5D, player.isCrouching() ? 0.7D : 0.95D, -Mth.sin(yaw) * 0.35D * arm + Mth.cos(yaw) * 0.5D);
    }

    @Override
    public ResourceLocation getTextureLocation(GrappleEntity rope) {
        return rope.isWeb() ? WEB : HOOK;
    }
}
