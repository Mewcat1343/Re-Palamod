package net.mew.repalamod.client.alchemy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alchemy.CauldronEntity;
import net.mew.repalamod.content.alchemy.ExtractorBlock;
import net.mew.repalamod.content.alchemy.ExtractorEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.machine.TankBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** The flowers turning above the cauldron, and the liquid inside the tanks. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AlchemyRenderers {
    private static final float SIDE = 0.03F;

    private AlchemyRenderers() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MachineRegistry.CAULDRON.get(), context -> AlchemyRenderers::cauldron);
        event.registerBlockEntityRenderer(MachineRegistry.TANK.get(), context -> AlchemyRenderers::tank);
        event.registerBlockEntityRenderer(MachineRegistry.EXTRACTOR.get(), context -> AlchemyRenderers::extractor);
    }

    private static void cauldron(CauldronEntity cauldron, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (cauldron.getLevel() == null) return;
        List<ItemStack> flowers = cauldron.flowers();
        float time = cauldron.getLevel().getGameTime() % 24000 + partialTick;
        int lit = LevelRenderer.getLightColor(cauldron.getLevel(), cauldron.getBlockPos().above());
        for (int i = 0; i < flowers.size(); i++) {
            pose.pushPose();
            pose.translate(0.5, 1.25 + Math.sin((time + i * 20) / 14) * 0.05, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2 + i * 360.0F / flowers.size()));
            pose.translate(flowers.size() == 1 ? 0 : 0.3, 0, 0);
            pose.scale(0.45F, 0.45F, 0.45F);
            Minecraft.getInstance().getItemRenderer().renderStatic(flowers.get(i), ItemDisplayContext.FIXED, lit, OverlayTexture.NO_OVERLAY, pose, buffers, cauldron.getLevel(), i);
            pose.popPose();
        }
    }

    /** The flask hangs under the tap, and shows how full it is. */
    private static void extractor(ExtractorEntity tap, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (tap.flask().isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5, 0.17, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-tap.getBlockState().getValue(ExtractorBlock.FACING).toYRot()));
        pose.scale(0.42F, 0.42F, 0.42F);
        // two crossed pictures give it a body
        for (int i = 0; i < 2; i++) {
            pose.mulPose(Axis.YP.rotationDegrees(i == 0 ? 45 : 90));
            Minecraft.getInstance().getItemRenderer().renderStatic(tap.flask(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, tap.getLevel(), 0);
        }
        pose.popPose();
    }

    private static void tank(TankBlockEntity tank, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FluidStack fluid = tank.tank().getFluid();
        if (fluid.isEmpty()) return;
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(look.getStillTexture(fluid));
        int color = look.getTintColor(fluid), glow = Math.max(light & 0xFFFF, fluid.getFluid().getFluidType().getLightLevel(fluid) << 4) | light & 0xFFFF0000;
        float top = SIDE + (1 - 2 * SIDE) * Math.min(1, fluid.getAmount() / (float) tank.tank().getCapacity());
        VertexConsumer buffer = buffers.getBuffer(RenderType.translucentMovingBlock());
        for (Direction side : Direction.values()) face(buffer, pose.last(), side, top, sprite, color, glow);
    }

    /** One face of the box from SIDE to 1 - SIDE, as high as the liquid, seen from outside. */
    private static void face(VertexConsumer buffer, PoseStack.Pose pose, Direction side, float top, TextureAtlasSprite sprite, int color, int light) {
        float a = SIDE, b = 1 - SIDE;
        float[][] corners = switch (side) {
            case UP -> new float[][] {{a, top, a}, {a, top, b}, {b, top, b}, {b, top, a}};
            case DOWN -> new float[][] {{a, a, b}, {a, a, a}, {b, a, a}, {b, a, b}};
            case NORTH -> new float[][] {{b, top, a}, {b, a, a}, {a, a, a}, {a, top, a}};
            case SOUTH -> new float[][] {{a, top, b}, {a, a, b}, {b, a, b}, {b, top, b}};
            case WEST -> new float[][] {{a, top, a}, {a, a, a}, {a, a, b}, {a, top, b}};
            case EAST -> new float[][] {{b, top, b}, {b, a, b}, {b, a, a}, {b, top, a}};
        };
        float high = side.getAxis().isVertical() ? 16 : 16 * top;
        float[][] uv = {{0, 0}, {0, high}, {16, high}, {16, 0}};
        int alpha = color >>> 24 == 0 ? 255 : color >>> 24;
        for (int i = 0; i < 4; i++) {
            buffer.vertex(pose.pose(), corners[i][0], corners[i][1], corners[i][2]).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                    .uv(sprite.getU(uv[i][0]), sprite.getV(uv[i][1])).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), side.getStepX(), side.getStepY(), side.getStepZ()).endVertex();
        }
    }
}
