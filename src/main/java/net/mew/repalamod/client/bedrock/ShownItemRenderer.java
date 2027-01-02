package net.mew.repalamod.client.bedrock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.ShownItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class ShownItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private ShownItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) renderer = new ShownItemRenderer(Minecraft.getInstance());
            return renderer;
        }
    };

    private ShownItemRenderer(Minecraft minecraft) {
        super(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof ShownItem item)) return;
        pose.pushPose();
        pose.translate(0.5F, item.lift, 0.5F);
        pose.scale(item.scale, item.scale, item.scale);
        BedrockModel.of(item.model).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RepalamodMod.id("textures/entity/" + item.texture + ".png"))), "", 0, light, overlay, 1.0F);
        pose.popPose();
    }
}
