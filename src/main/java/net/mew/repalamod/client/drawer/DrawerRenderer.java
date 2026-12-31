package net.mew.repalamod.client.drawer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.block.FacingBlock;
import net.mew.repalamod.content.drawer.DrawerEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The item and its number on the front. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DrawerRenderer implements BlockEntityRenderer<DrawerEntity> {
    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MachineRegistry.DRAWER.get(), context -> new DrawerRenderer());
    }

    @Override
    public void render(DrawerEntity drawer, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (drawer.count() == 0 || drawer.getLevel() == null) return;
        Direction front = drawer.getBlockState().getValue(FacingBlock.FACING);
        int lit = LevelRenderer.getLightColor(drawer.getLevel(), drawer.getBlockPos().relative(front));
        Minecraft minecraft = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-front.toYRot()));
        pose.translate(0, 0.07, 0.505);
        pose.pushPose();
        // flattened, like a picture of the item
        pose.scale(0.5F, 0.5F, 0.02F);
        minecraft.getItemRenderer().renderStatic(drawer.kind(), ItemDisplayContext.GUI, lit, OverlayTexture.NO_OVERLAY, pose, buffers, drawer.getLevel(), 0);
        pose.popPose();

        String number = shorten(drawer.count());
        Font font = minecraft.font;
        pose.translate(0, -0.31, 0.004);
        pose.scale(0.014F, -0.014F, 0.014F);
        font.drawInBatch(number, -font.width(number) / 2.0F, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, lit);
        pose.popPose();
    }

    private static String shorten(int count) {
        return count < 10_000 ? String.valueOf(count) : count / 1000 + "k";
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
