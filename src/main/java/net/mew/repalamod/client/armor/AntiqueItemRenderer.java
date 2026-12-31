package net.mew.repalamod.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.armor.AntiqueArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

/** The antique armour as an item is the armour itself, not a picture of it. */
final class AntiqueItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEXTURE = RepalamodMod.id("textures/models/armor/antique.png");
    private static AntiqueItemRenderer instance;
    private final Map<EquipmentSlot, GeoArmorModel> models = new EnumMap<>(EquipmentSlot.class);

    private AntiqueItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static AntiqueItemRenderer instance() {
        return instance == null ? instance = new AntiqueItemRenderer() : instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof AntiqueArmorItem armor)) return;
        GeoArmorModel model = models.computeIfAbsent(armor.getEquipmentSlot(), GeoArmorModel::antique);
        model.animate(net.minecraft.Util.getMillis() / 50);
        float[] box = model.bounds();
        float size = 0.95F / Math.max(box[3] - box[0], Math.max(box[4] - box[1], box[5] - box[2]));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // the models of the game hang by the feet and look to the north
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(size, size, size);
        pose.translate(-(box[0] + box[3]) / 2, -(box[1] + box[4]) / 2, -(box[2] + box[5]) / 2);
        model.renderToBuffer(pose, ItemRenderer.getFoilBufferDirect(buffers, RenderType.entityCutoutNoCull(TEXTURE), false, stack.hasFoil()), light, overlay, 1, 1, 1, 1);
        pose.popPose();
    }
}
