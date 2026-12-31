package net.mew.repalamod.client.pet;

import net.mew.repalamod.content.pet.PetEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The snail and the crab: one class per shape, animated here. */
public abstract class PetModel extends HierarchicalModel<PetEntity> {
    private final ModelPart root;

    protected PetModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PetEntity pet, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        move(pet, limbSwing, limbSwingAmount, age, headYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
    }

    protected abstract void move(PetEntity pet, float swing, float amount, float age, float yaw, float pitch);

    public static class Snail extends PetModel {
        private final ModelPart foot, neck, shell, rightEye, leftEye;

        public Snail(ModelPart root) {
            super(root);
            foot = root.getChild("foot");
            shell = root.getChild("shell");
            neck = root.getChild("neck");
            rightEye = neck.getChild("right_eye");
            leftEye = neck.getChild("left_eye");
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2, -5, 5, 2, 13), PartPose.offset(0, 24, 0));
            PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 15).addBox(-2, -5, -3, 4, 6, 3), PartPose.offset(0, 22, -4));
            CubeListBuilder eye = CubeListBuilder.create().texOffs(14, 15).addBox(-0.5F, -3, -0.5F, 1, 3, 1).texOffs(18, 15).addBox(-1, -4.5F, -1, 2, 2, 2);
            neck.addOrReplaceChild("right_eye", eye, PartPose.offsetAndRotation(-1.3F, -5, -2, 0.2F, 0, -0.25F));
            neck.addOrReplaceChild("left_eye", eye, PartPose.offsetAndRotation(1.3F, -5, -2, 0.2F, 0, 0.25F));
            root.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 26).addBox(-3, -9, -4.5F, 6, 9, 9)
                    .texOffs(30, 26).addBox(-4, -7.5F, -3, 8, 6, 6).texOffs(30, 38).addBox(-4.7F, -6, -1.5F, 9, 3, 3), PartPose.offsetAndRotation(0, 22.5F, 2, -0.12F, 0, 0));
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        protected void move(PetEntity pet, float swing, float amount, float age, float yaw, float pitch) {
            float slide = Mth.sin(swing * 0.9F) * amount;
            foot.zScale = 1 + slide * 0.12F;
            neck.yRot = yaw * 0.6F;
            neck.xRot = pitch * 0.4F + slide * 0.15F;
            rightEye.zRot += Mth.sin(age * 0.09F) * 0.12F;
            leftEye.zRot += Mth.cos(age * 0.11F) * 0.12F;
            shell.zRot = Mth.sin(swing * 0.45F) * amount * 0.12F;
            if (pet.isInSittingPose()) {
                neck.y += 2.5F;
                neck.z += 3;
                shell.y += 1;
            }
        }
    }

    public static class Crab extends PetModel {
        private static final int LEGS = 3;
        private final ModelPart body, rightClaw, leftClaw;
        private final ModelPart[] right = new ModelPart[LEGS], left = new ModelPart[LEGS];

        public Crab(ModelPart root) {
            super(root);
            body = root.getChild("body");
            rightClaw = body.getChild("right_claw");
            leftClaw = body.getChild("left_claw");
            for (int i = 0; i < LEGS; i++) {
                right[i] = body.getChild("right_leg" + i);
                left[i] = body.getChild("left_leg" + i);
            }
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -4, -3.5F, 10, 4, 7)
                    .texOffs(0, 11).addBox(-3, -5, -2, 6, 1, 4).texOffs(34, 0).addBox(-2.5F, -7, -3, 1, 3, 1).texOffs(34, 0).addBox(1.5F, -7, -3, 1, 3, 1)
                    .texOffs(38, 0).addBox(-3, -8, -3.5F, 2, 2, 2).texOffs(38, 0).addBox(1, -8, -3.5F, 2, 2, 2), PartPose.offset(0, 21, 0));
            for (int side = -1; side <= 1; side += 2) {
                String name = side < 0 ? "right" : "left";
                CubeListBuilder claw = CubeListBuilder.create().mirror(side > 0).texOffs(20, 11).addBox(-1, -1, -4, 2, 2, 4).texOffs(0, 16).addBox(-2, -2, -9, 4, 3, 5).texOffs(18, 17).addBox(-2, 1, -8, 3, 1, 4);
                body.addOrReplaceChild(name + "_claw", claw, PartPose.offsetAndRotation(5 * side, -2, -2, 0, 0.35F * -side, 0));
                for (int i = 0; i < LEGS; i++) {
                    CubeListBuilder leg = CubeListBuilder.create().mirror(side > 0).texOffs(32, 11).addBox(side < 0 ? -6 : 0, -0.5F, -0.5F, 6, 1, 1);
                    body.addOrReplaceChild(name + "_leg" + i, leg, PartPose.offsetAndRotation(4.5F * side, -1, 2.4F * i - 1, 0, 0.3F * (i - 1) * -side, 0.55F * side));
                }
            }
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        protected void move(PetEntity pet, float swing, float amount, float age, float yaw, float pitch) {
            body.yRot = yaw * 0.25F;
            for (int i = 0; i < LEGS; i++) {
                float step = Mth.cos(swing * 1.6F + i * 2.1F) * amount * 0.7F;
                right[i].zRot -= Math.max(0, step);
                left[i].zRot += Math.max(0, -step);
                right[i].yRot += step * 0.5F;
                left[i].yRot += step * 0.5F;
            }
            float open = Mth.sin(age * 0.12F) * 0.08F, blow = Mth.sin(attackTime * Mth.PI);
            rightClaw.xRot = -0.25F + open - blow;
            leftClaw.xRot = -0.25F - open - blow;
            if (pet.isInSittingPose()) body.y += 1.8F;
        }
    }
}
