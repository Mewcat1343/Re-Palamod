package net.mew.repalamod.client.finder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.Heads;
import net.mew.repalamod.content.finder.HomeGuardEntity;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

/** The skin of the owner of the home: half transparent asleep, whole once awake. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class HomeGuardRenderer extends MobRenderer<HomeGuardEntity, PlayerModel<HomeGuardEntity>> {
    private static final float ASLEEP = 0.45F;

    private HomeGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new Ghost(context), 0.5F);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.HOME_GUARD.get(), HomeGuardRenderer::new);
    }

    @Override
    public void render(HomeGuardEntity guard, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ((Ghost) model).alpha = guard.isAwake() ? 1 : ASLEEP;
        shadowRadius = guard.isAwake() ? 0.5F : 0;
        super.render(guard, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(HomeGuardEntity guard, PoseStack pose, float partialTick) {
        pose.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(HomeGuardEntity guard, boolean visible, boolean translucent, boolean glowing) {
        return guard.isAwake() ? super.getRenderType(guard, visible, translucent, glowing) : RenderType.entityTranslucent(getTextureLocation(guard));
    }

    @Override
    public ResourceLocation getTextureLocation(HomeGuardEntity guard) {
        return Heads.skin(guard.player());
    }

    private static final class Ghost extends PlayerModel<HomeGuardEntity> {
        private float alpha = 1;

        private Ghost(EntityRendererProvider.Context context) {
            super(context.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            super.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha * this.alpha);
        }
    }
}
