package net.mew.repalamod.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GuardianBossRenderer extends MobRenderer<GuardianBossEntity, GuardianBossModel> {
    private static final float SCALE = 1.45F;
    private final ResourceLocation texture;

    public GuardianBossRenderer(EntityRendererProvider.Context context, BossKind kind) {
        super(context, new GuardianBossModel(context.bakeLayer(layer(kind))), 0.9F);
        texture = RepalamodMod.id("textures/entity/boss/" + kind.id() + ".png");
        RenderType glow = RenderType.eyes(RepalamodMod.id("textures/entity/boss/" + kind.id() + "_glow.png"));
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    private static ModelLayerLocation layer(BossKind kind) {
        return new ModelLayerLocation(RepalamodMod.id("boss_" + kind.id()), "main");
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (BossKind kind : BossKind.values()) event.registerLayerDefinition(layer(kind), () -> GuardianBossModel.create(kind));
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // the three others have a body of Paladium Bedrock
        for (BossKind kind : List.of(BossKind.MANELIOS, BossKind.VORAGOS)) event.registerEntityRenderer(ModEntities.BOSSES.get(kind).get(), context -> new GuardianBossRenderer(context, kind));
    }

    /** Comes out of the ground when it is called. */
    @Override
    protected void setupRotations(GuardianBossEntity boss, PoseStack pose, float age, float bodyYaw, float partialTick) {
        pose.translate(0.0F, -boss.rising(partialTick) * boss.getBbHeight(), 0.0F);
        super.setupRotations(boss, pose, age, bodyYaw, partialTick);
    }

    @Override
    protected void scale(GuardianBossEntity boss, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(GuardianBossEntity boss) {
        return texture;
    }
}
