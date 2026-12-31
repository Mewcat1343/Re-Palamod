package net.mew.repalamod.client.gadget;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.gadget.HangGliderItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The sail in the back of a player who glides, when the world shows it. Same size and place as Paladium's Bedrock model. */
public class GliderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = RepalamodMod.id("textures/entities/hang_glider.png");
    /** In blocks, downwards from the neck. */
    private static final float SIDE = 1, TOP = -0.9F / 16, BOTTOM = 13.1F / 16, BACK = 3.3F / 16;

    private GliderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible() || !HangGliderItem.showsSail(player, player.getMainHandItem()) && !HangGliderItem.showsSail(player, player.getOffhandItem())) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        corner(out, pose.last(), light, -SIDE, TOP, 0, 0);
        corner(out, pose.last(), light, -SIDE, BOTTOM, 0, 1);
        corner(out, pose.last(), light, SIDE, BOTTOM, 1, 1);
        corner(out, pose.last(), light, SIDE, TOP, 1, 0);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, PoseStack.Pose at, int light, float x, float y, float u, float v) {
        out.vertex(at.pose(), x, y, BACK).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), 0, 0, 1).endVertex();
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new GliderLayer(renderer));
            }
        }
    }
}
