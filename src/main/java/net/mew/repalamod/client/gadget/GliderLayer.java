package net.mew.repalamod.client.gadget;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.gadget.HangGliderItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** The open wing over a player who glides, and the arms that hold its bar. */
public class GliderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = RepalamodMod.id("textures/entities/hang_glider.png");
    /** In blocks around the neck, downwards: how high the wing is, and how far its points are. */
    private static final float KEEL = -1.15F, EDGE = -0.95F, NOSE = -1.2F, TAIL = 0.75F, TIP = 1.75F, TIP_BACK = 0.95F, HAND = -0.52F;

    /** Made with the item, before the game draws any player: the models only know the poses that exist by then. */
    private static final HumanoidModel.ArmPose HANG = HumanoidModel.ArmPose.create("REPALAMOD_HANG_GLIDER", true, (model, entity, arm) -> {
        model.rightArm.xRot = model.leftArm.xRot = -(float) Math.PI + 0.15F;
        model.rightArm.yRot = model.leftArm.yRot = 0;
        model.rightArm.zRot = 0.12F;
        model.leftArm.zRot = -0.12F;
    });

    /** For the item: holds the bar with both hands. */
    public static final IClientItemExtensions EXTENSION = new IClientItemExtensions() {
        @Nullable
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return HangGliderItem.isOpen(entity, stack) ? HANG : null;
        }
    };

    private GliderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible() || !HangGliderItem.isOpen(player, player.getMainHandItem()) && !HangGliderItem.isOpen(player, player.getOffhandItem())) return;
        pose.pushPose();
        // the cloth trembles
        pose.translate(0, Math.sin(age * 0.5F) * 0.01F, 0);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Matrix4f at = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        for (int side = -1; side <= 1; side += 2) {
            // half a wing: the nose, the tip, the tail and the back of the keel
            corner(out, at, normal, light, 0, KEEL, NOSE, 0, 0);
            corner(out, at, normal, light, side * TIP, EDGE, TIP_BACK, 1, 0.62F);
            corner(out, at, normal, light, side * TIP * 0.5F, (KEEL + EDGE) / 2 + 0.03F, TAIL + 0.02F, 0.5F, 0.86F);
            corner(out, at, normal, light, 0, KEEL, TAIL, 0, 0.86F);
            bar(out, at, normal, light, side * 0.36F, HAND, -0.02F, side * 0.08F, KEEL + 0.02F, -0.05F);
        }
        bar(out, at, normal, light, -0.45F, HAND, -0.02F, 0.45F, HAND, -0.02F);
        bar(out, at, normal, light, 0, KEEL + 0.02F, NOSE, 0, KEEL + 0.02F, TAIL);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, Matrix4f at, Matrix3f normal, int light, float x, float y, float z, float u, float v) {
        out.vertex(at, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, 0, -1, 0).endVertex();
    }

    /** Two crossed strips, thin enough to look round. */
    private static void bar(VertexConsumer out, Matrix4f at, Matrix3f normal, int light, float x, float y, float z, float toX, float toY, float toZ) {
        float thick = 0.03F;
        for (int turn = 0; turn < 2; turn++) {
            float dx = turn == 0 && Math.abs(toX - x) < 0.5F ? thick : 0, dy = turn == 1 || Math.abs(toX - x) >= 0.5F ? thick : 0, dz = turn == 1 && dy == 0 || turn == 0 && dx == 0 ? thick : 0;
            if (turn == 1) {
                dz = Math.abs(toZ - z) < 0.5F ? thick : 0;
                dy = dz == 0 ? thick : 0;
            }
            corner(out, at, normal, light, x - dx, y - dy, z - dz, 0, 0.89F);
            corner(out, at, normal, light, x + dx, y + dy, z + dz, 0, 0.99F);
            corner(out, at, normal, light, toX + dx, toY + dy, toZ + dz, 1, 0.99F);
            corner(out, at, normal, light, toX - dx, toY - dy, toZ - dz, 1, 0.89F);
        }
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
