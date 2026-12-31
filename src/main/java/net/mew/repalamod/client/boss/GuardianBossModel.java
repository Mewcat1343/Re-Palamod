package net.mew.repalamod.client.boss;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A stone giant with long arms and three stones turning around it. The guardians only differ by their crown and texture. */
public class GuardianBossModel extends HierarchicalModel<GuardianBossEntity> {
    private static final int STONES = 3;
    private final ModelPart root, body, head, rightArm, leftArm, rightLeg, leftLeg;
    private final ModelPart[] stones = new ModelPart[STONES];

    public GuardianBossModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        for (int i = 0; i < STONES; i++) stones[i] = root.getChild("stone" + i);
    }

    public static LayerDefinition create(BossKind kind) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-6, -15, -3.5F, 12, 10, 7).texOffs(0, 33).addBox(-4, -5, -2.5F, 8, 5, 5), PartPose.offset(0, 15, 0));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, -15, -1));
        CubeListBuilder right = CubeListBuilder.create().texOffs(38, 0).addBox(-5, -3, -3, 6, 6, 6).texOffs(40, 14).addBox(-4, 3, -2, 4, 12, 4);
        CubeListBuilder left = CubeListBuilder.create().mirror().texOffs(38, 0).addBox(-1, -3, -3, 6, 6, 6).texOffs(40, 14).addBox(0, 3, -2, 4, 12, 4);
        body.addOrReplaceChild("right_arm", right, PartPose.offset(-7, -12, 0));
        body.addOrReplaceChild("left_arm", left, PartPose.offset(7, -12, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(40, 32).addBox(-2, 0, -2, 4, 9, 4), PartPose.offset(-2.5F, 15, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror().texOffs(40, 32).addBox(-2, 0, -2, 4, 9, 4), PartPose.offset(2.5F, 15, 0));
        for (int i = 0; i < STONES; i++) {
            root.addOrReplaceChild("stone" + i, CubeListBuilder.create().texOffs(26, 33).addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3), PartPose.ZERO);
        }
        crown(kind, head);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void crown(BossKind kind, PartDefinition head) {
        CubeListBuilder spike = CubeListBuilder.create().texOffs(26, 39).addBox(-1, -5, -1, 2, 5, 2);
        switch (kind) {
            // two fins, swept back
            case MANELIOS -> {
                head.addOrReplaceChild("fin_right", spike, PartPose.offsetAndRotation(-4, -4, 1, -0.9F, 0, -0.9F));
                head.addOrReplaceChild("fin_left", spike, PartPose.offsetAndRotation(4, -4, 1, -0.9F, 0, 0.9F));
                head.addOrReplaceChild("crest", spike, PartPose.offsetAndRotation(0, -7, 1, -0.6F, 0, 0));
            }
            // long horns
            case NIMBRIA -> {
                for (int side = -1; side <= 1; side += 2) {
                    PartDefinition horn = head.addOrReplaceChild("horn" + side, spike, PartPose.offsetAndRotation(3 * side, -7, 0, 0, 0, 0.6F * side));
                    horn.addOrReplaceChild("tip", spike, PartPose.offsetAndRotation(0, -4.5F, 0, 0, 0, -0.8F * side));
                }
            }
            // a mushroom cap
            case TALIKUS -> head.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(0, 46).addBox(-7, -4, -7, 14, 4, 14), PartPose.offsetAndRotation(0, -7, 0, -0.08F, 0, 0.05F));
            // flames all around
            case VITALYS -> {
                for (int i = 0; i < 6; i++) {
                    float angle = Mth.TWO_PI * i / 6;
                    head.addOrReplaceChild("flame" + i, spike, PartPose.offsetAndRotation(Mth.sin(angle) * 3, -7, Mth.cos(angle) * 3, -0.35F * Mth.cos(angle), 0, 0.35F * Mth.sin(angle)));
                }
            }
            // branches of a dead tree, one longer than the other
            case VORAGOS -> {
                for (int side = -1; side <= 1; side += 2) {
                    PartDefinition branch = head.addOrReplaceChild("branch" + side, spike, PartPose.offsetAndRotation(3 * side, -7, 1, -0.3F, 0, 0.7F * side));
                    PartDefinition bend = branch.addOrReplaceChild("bend", spike, PartPose.offsetAndRotation(0, -4.5F, 0, 0.2F, 0, -0.5F * side));
                    bend.addOrReplaceChild("twig", spike, PartPose.offsetAndRotation(0, -2, 0, 0.3F, 0, 1.0F * side));
                    if (side > 0) bend.addOrReplaceChild("end", spike, PartPose.offsetAndRotation(0, -4.5F, 0, -0.4F, 0, -0.4F));
                }
                head.addOrReplaceChild("thorn", spike, PartPose.offsetAndRotation(0, -7, -2, 0.3F, 0, 0));
            }
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GuardianBossEntity boss, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float step = Mth.cos(limbSwing * 0.55F) * limbSwingAmount;
        rightLeg.xRot = step * 1.1F;
        leftLeg.xRot = -step * 1.1F;
        rightArm.xRot = -step * 0.7F;
        leftArm.xRot = step * 0.7F;
        body.y += Mth.sin(age * 0.08F) * 0.4F;
        rightArm.zRot = 0.08F + Mth.sin(age * 0.08F) * 0.03F;
        leftArm.zRot = -rightArm.zRot;
        if (attackTime > 0) {
            float blow = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= blow * 2.0F;
            leftArm.xRot -= blow * 2.0F;
            body.xRot = blow * 0.25F;
        }
        boolean casting = boss.isCasting();
        if (casting) {
            rightArm.xRot = leftArm.xRot = -2.7F + Mth.sin(age * 0.9F) * 0.08F;
            rightArm.zRot = -0.3F;
            leftArm.zRot = 0.3F;
        }
        for (int i = 0; i < STONES; i++) {
            float angle = age * (casting ? 0.35F : 0.06F) + Mth.TWO_PI * i / STONES;
            stones[i].setPos(Mth.cos(angle) * 14, 4 + Mth.sin(age * 0.1F + i * 2) * 3, Mth.sin(angle) * 14);
            stones[i].yRot = -angle * 2;
            stones[i].xRot = angle;
        }
    }
}
