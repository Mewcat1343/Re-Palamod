package net.mew.repalamod.client.golem;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.golem.GolemEntity;
import net.mew.repalamod.content.golem.GolemItems;
import net.mew.repalamod.content.golem.GolemSheet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The body of an iron golem in the stone of the guardian, its skins and its hats. */
public class GolemRenderer extends MobRenderer<GolemEntity, GolemRenderer.Model> {
    private static final ResourceLocation TEXTURE = RepalamodMod.id("textures/entity/golem/golem.png"), KAWAII = RepalamodMod.id("textures/entity/golem/kawaii.png");
    /** A name with these words, as on Paladium, has a surprise. */
    private static final String PROTECTOR = "protector r.y";

    public GolemRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.IRON_GOLEM)), 0.7F);
        addLayer(new Hat(this));
    }

    @Override
    public ResourceLocation getTextureLocation(GolemEntity golem) {
        GolemItems.Cosmetic skin = GolemItems.Cosmetic.of(golem.sheet(), GolemSheet.SKIN);
        return skin != null ? skin.texture() : golem.sheet().name().toLowerCase(java.util.Locale.ROOT).contains(PROTECTOR) ? KAWAII : TEXTURE;
    }

    @Override
    protected void setupRotations(GolemEntity golem, PoseStack pose, float age, float yaw, float partialTick) {
        super.setupRotations(golem, pose, age, yaw, partialTick);
        if (golem.walkAnimation.speed() < 0.01D) return;
        float step = golem.walkAnimation.position(partialTick) + 6;
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(6.5F * (Math.abs(step % 13 - 6.5F) - 3.25F) / 3.25F));
    }

    public static class Model extends HierarchicalModel<GolemEntity> {
        private final ModelPart root, head, rightArm, leftArm, rightLeg, leftLeg;

        Model(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            rightArm = root.getChild("right_arm");
            leftArm = root.getChild("left_arm");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(GolemEntity golem, float swing, float amount, float age, float yaw, float pitch) {
            boolean asleep = golem.waking() > 0 || golem.sheet().broken() != null;
            head.yRot = asleep ? 0 : yaw * Mth.DEG_TO_RAD;
            head.xRot = asleep ? 0.45F : pitch * Mth.DEG_TO_RAD;
            rightLeg.xRot = -1.5F * Mth.triangleWave(swing, 13) * amount;
            leftLeg.xRot = 1.5F * Mth.triangleWave(swing, 13) * amount;
            rightLeg.yRot = leftLeg.yRot = 0;
        }

        @Override
        public void prepareMobModel(GolemEntity golem, float swing, float amount, float partialTick) {
            if (golem.swing() > 0) {
                rightArm.xRot = leftArm.xRot = -2 + 1.5F * Mth.triangleWave(golem.swing() - partialTick, 10);
            } else {
                rightArm.xRot = (-0.2F + 1.5F * Mth.triangleWave(swing, 13)) * amount;
                leftArm.xRot = (-0.2F - 1.5F * Mth.triangleWave(swing, 13)) * amount;
            }
        }
    }

    private static final class Hat extends RenderLayer<GolemEntity, Model> {
        private final ModelPart hat = shape();

        Hat(RenderLayerParent<GolemEntity, Model> parent) {
            super(parent);
        }

        private static ModelPart shape() {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create().texOffs(0, 0).addBox(-8, 0, -8, 16, 1, 16).texOffs(0, 17).addBox(-4.5F, -4, -4.5F, 9, 4, 9), PartPose.offset(0, -13, -1.5F));
            return LayerDefinition.create(mesh, 64, 32).bakeRoot();
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GolemEntity golem, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
            GolemItems.Cosmetic worn = GolemItems.Cosmetic.of(golem.sheet(), GolemSheet.HAT);
            if (worn == null || golem.isInvisible()) return;
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            hat.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(worn.texture())), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
