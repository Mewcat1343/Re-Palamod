package net.mew.repalamod.client.bedrock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.BossPropEntity;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.expedition.DungeonMerchantEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The creatures with a body of Paladium Bedrock: three guardians, what they call from the ground and the merchants of the dungeons. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BedrockRenderers {
    private BedrockRenderers() {}

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> BedrockModel.reload());
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOSSES.get(BossKind.NIMBRIA).get(), context -> new Guardian(context, "boss_miner"));
        event.registerEntityRenderer(ModEntities.BOSSES.get(BossKind.TALIKUS).get(), context -> new Guardian(context, "boss_farmer"));
        event.registerEntityRenderer(ModEntities.BOSSES.get(BossKind.VITALYS).get(), context -> new Guardian(context, "boss_hunter"));
        event.registerEntityRenderer(ModEntities.BOSS_PROP.get(), Prop::new);
        event.registerBlockEntityRenderer(MachineRegistry.WITHER_RECEPTACLE.get(), ShownBlockRenderer::new);
        event.registerBlockEntityRenderer(MachineRegistry.EXPEDITION_GATE.get(), ShownBlockRenderer::new);
        event.registerBlockEntityRenderer(MachineRegistry.DUNGEON_CHEST.get(), ShownBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.DUNGEON_MERCHANT.get(), Merchant::new);
    }

    /** One model, and an animation chosen at each frame. */
    private abstract static class Base<T extends Entity> extends EntityRenderer<T> {
        private final float scale;

        Base(EntityRendererProvider.Context context, float scale, float shadow) {
            super(context);
            this.scale = scale;
            shadowRadius = shadow;
        }

        abstract String model(T entity);

        final void draw(T entity, String animation, float ticks, float yaw, float shade, boolean red, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.scale(scale, scale, scale);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            BedrockModel.of(model(entity)).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity))), animation, Math.max(0.0F, ticks) / 20.0F, light, OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(red)), shade);
            pose.popPose();
        }

        static float bodyYaw(LivingEntity entity, float partialTick) {
            return Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return RepalamodMod.id("textures/entity/" + model(entity) + ".png");
        }
    }

    private static final class Guardian extends Base<GuardianBossEntity> {
        /** Ticks of the end of the rise, when the machine wakes up. */
        private static final float WAKING = 19.0F;
        private final String name;

        Guardian(EntityRendererProvider.Context context, String name) {
            super(context, 0.78F, 1.1F);
            this.name = name;
        }

        @Override
        String model(GuardianBossEntity boss) {
            return "job_boss/" + name;
        }

        private static String power(GuardianBossEntity boss) {
            return switch (boss.kind()) {
                case NIMBRIA -> boss.power() == 0 ? "dig" : "shot";
                case TALIKUS -> boss.power() == 0 ? "down" : "launch";
                default -> new String[] {"invocation", "shot_red", "shot_orange", "shot_green", "shot_black"}[Mth.clamp(boss.power(), 0, 4)];
            };
        }

        @Override
        public void render(GuardianBossEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            BedrockModel model = BedrockModel.of(model(boss));
            float rising = boss.rising(partialTick) * GuardianBossEntity.RISING_TICKS, age = boss.tickCount + partialTick, since = age - boss.gestureStart();
            String animation;
            float ticks = age;
            if (boss.deathTime > 0) {
                animation = "death";
                ticks = boss.deathTime + partialTick;
            } else if (rising > WAKING) {
                animation = "spawn_idle";
            } else if (rising > 0) {
                animation = "activation";
                ticks = WAKING - rising;
            } else {
                String gesture = boss.isPunching() ? "punch_1" : boss.power() >= 0 ? power(boss) : "";
                boolean busy = !gesture.isEmpty() && since < model.length(gesture) * 20.0F;
                animation = busy ? gesture : boss.walkAnimation.speed() > 0.1F ? "walk" : "idle";
                if (busy) ticks = since;
            }
            pose.pushPose();
            pose.translate(0.0F, -Math.max(0.0F, rising - WAKING) / (GuardianBossEntity.RISING_TICKS - WAKING) * boss.getBbHeight(), 0.0F);
            draw(boss, animation, ticks, bodyYaw(boss, partialTick), boss.isDark() ? 0.42F : 1.0F, boss.hurtTime > 0, pose, buffers, light);
            pose.popPose();
            super.render(boss, yaw, partialTick, pose, buffers, light);
        }
    }

    private static final class Prop extends Base<BossPropEntity> {
        Prop(EntityRendererProvider.Context context) {
            super(context, 1.0F, 0.0F);
        }

        @Override
        String model(BossPropEntity prop) {
            return prop.kind() == BossPropEntity.Kind.DRILL ? "job_boss/boss_miner_dig" : "job_boss/boss_farmer_plant";
        }

        @Override
        public ResourceLocation getTextureLocation(BossPropEntity prop) {
            return prop.kind() == BossPropEntity.Kind.DRILL ? RepalamodMod.id("textures/entity/job_boss/boss_miner.png") : super.getTextureLocation(prop);
        }

        @Override
        public void render(BossPropEntity prop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = prop.tickCount + partialTick;
            if (prop.kind() == BossPropEntity.Kind.PLANT) {
                // it grows, bites and withers
                String animation = age < 17.5F ? "evolution" : age < 47.5F ? "attack" : "death";
                draw(prop, animation, age < 17.5F ? age : age < 47.5F ? age - 17.5F : age - 47.5F, prop.getYRot(), 1.0F, false, pose, buffers, light);
            } else {
                // out of the ground and back in 63 ticks of its own time
                draw(prop, "idle", age * 63.0F / prop.kind().ticks, prop.getYRot(), 1.0F, false, pose, buffers, light);
            }
        }
    }

    private static final class Merchant extends Base<DungeonMerchantEntity> {
        private static final float SPAWN = 80.0F, GREETING = 80.0F;

        Merchant(EntityRendererProvider.Context context) {
            super(context, 0.9F, 0.5F);
        }

        @Override
        String model(DungeonMerchantEntity merchant) {
            return merchant.isMammon() ? "merchant/mammon" : "merchant/mephisto";
        }

        @Override
        public void render(DungeonMerchantEntity merchant, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = merchant.tickCount + partialTick, since = merchant.greeted() < 0 ? GREETING : age - merchant.greeted();
            String animation = age < SPAWN ? "spawn" : since < GREETING ? "interact" : "idle";
            draw(merchant, animation, age < SPAWN ? age : since < GREETING ? since : age, bodyYaw(merchant, partialTick), 1.0F, false, pose, buffers, light);
            super.render(merchant, yaw, partialTick, pose, buffers, light);
        }
    }
}
