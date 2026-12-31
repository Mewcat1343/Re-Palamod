package net.mew.repalamod.client.builder_wand;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.content.wand.BuilderWandItem;
import net.mew.repalamod.content.wand.WandShape;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class BuilderWandPreview {
    private BuilderWandPreview() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) return;

        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof BuilderWandItem)) held = player.getOffhandItem();
        if (!(held.getItem() instanceof BuilderWandItem wand)) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        Item blockItem = mc.level.getBlockState(hit.getBlockPos()).getBlock().asItem();
        int limit = Math.min(wand.maxBlocks(), WandShape.available(player, blockItem));
        List<BlockPos> positions = WandShape.compute(mc.level, hit.getBlockPos(), hit.getDirection(), limit);
        if (positions.isEmpty()) return;

        float r = (wand.color() >> 16 & 255) / 255F;
        float g = (wand.color() >> 8 & 255) / 255F;
        float b = (wand.color() & 255) / 255F;
        float alpha = 0.28F + 0.10F * Mth.sin(Util.getMillis() / 250F);

        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (BlockPos pos : positions) {
            AABB box = new AABB(pos).inflate(0.002D).move(-cam.x, -cam.y, -cam.z);
            DebugRenderer.renderFilledBox(pose, buffers, box, r, g, b, alpha);
            LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), box, r, g, b, 1F);
        }
        buffers.endBatch(RenderType.debugFilledBox());
        buffers.endBatch(RenderType.lines());
    }
}
