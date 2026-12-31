package net.mew.repalamod.client.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.armor.Jetpacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Two tanks and their straps on the back of the wearer, and the key that starts them. */
public final class JetpackModel {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(RepalamodMod.id("jetpack"), "main");

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private HumanoidModel<LivingEntity> model;

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            if (model == null) model = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER));
            return model;
        }
    };

    private JetpackModel() {}

    private static LayerDefinition layer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        var root = mesh.getRoot();
        for (String part : new String[] {"head", "hat", "right_arm", "left_arm", "right_leg", "left_leg"}) root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.6F))
                .texOffs(0, 16).addBox(-4.2F, 1.0F, 2.6F, 4.0F, 9.0F, 4.0F)
                .texOffs(0, 16).mirror().addBox(0.2F, 1.0F, 2.6F, 4.0F, 9.0F, 4.0F).mirror(false)
                .texOffs(24, 0).addBox(-3.2F, 0.0F, 3.6F, 2.0F, 1.0F, 2.0F).texOffs(24, 0).addBox(1.2F, 0.0F, 3.6F, 2.0F, 1.0F, 2.0F)
                .texOffs(16, 16).addBox(-3.7F, 10.0F, 3.1F, 3.0F, 2.0F, 3.0F).texOffs(16, 16).addBox(0.7F, 10.0F, 3.1F, 3.0F, 2.0F, 3.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(LAYER, JetpackModel::layer);
        }
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
    public static final class Key {
        private static boolean told;

        private Key() {}

        /** The first jump leaves the ground, the key kept down starts the engine. */
        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent event) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (event.phase != TickEvent.Phase.END || player == null) return;
            boolean on = player.input.jumping && !player.onGround() && Jetpacks.canFly(player);
            if (on) Jetpacks.push(player);
            if (on != told) RepalamodMod.PACKET_HANDLER.sendToServer(new Jetpacks.Thrust(on));
            told = on;
        }
    }
}
