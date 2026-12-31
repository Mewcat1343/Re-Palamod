package net.mew.repalamod.client.chest;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class MetalChestItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private MetalChestItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) renderer = new MetalChestItemRenderer(Minecraft.getInstance());
            return renderer;
        }
    };

    private MetalChestRenderer chest;

    private MetalChestItemRenderer(Minecraft minecraft) {
        super(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
    }

    /** Models change with the resource packs. */
    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        chest = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (chest == null) chest = new MetalChestRenderer(Minecraft.getInstance().getEntityModels());
        chest.draw(((BlockItem) stack.getItem()).getBlock(), 0.0F, 0.0F, pose, buffers, light, overlay);
    }
}
