package net.mew.repalamod.client.caveblock_highlight;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.mew.repalamod.registry.ModTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class EndiumCaveblockHighlight {
    private static final int RANGE = 48;
    private static final int REFRESH_TICKS = 5;
    private static final int MAX_OUTLINES = 1024;
    private static final float RED = 0.18F, GREEN = 0.52F, BLUE = 1F;

    private static final List<AABB> OUTLINES = new ArrayList<>();
    private static int ticks;

    private EndiumCaveblockHighlight() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            OUTLINES.clear();
            return;
        }
        if (++ticks % REFRESH_TICKS == 0) refresh(mc.level, mc.player);
    }

    private static void refresh(ClientLevel level, Player player) {
        OUTLINES.clear();
        Vec3 eye = player.getEyePosition();
        int radius = (RANGE >> 4) + 1;
        int pcx = player.blockPosition().getX() >> 4;
        int pcz = player.blockPosition().getZ() >> 4;
        double maxSq = (double) RANGE * RANGE;
        for (int cx = pcx - radius; cx <= pcx + radius; cx++) {
            for (int cz = pcz - radius; cz <= pcz + radius; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (OUTLINES.size() >= MAX_OUTLINES) return;
                    BlockPos pos = be.getBlockPos();
                    if (eye.distanceToSqr(Vec3.atCenterOf(pos)) > maxSq || !isContainer(be)) continue;
                    if (seenThroughCaveblock(level, eye, pos)) OUTLINES.add(new AABB(pos).inflate(0.002D));
                }
            }
        }
    }

    private static boolean isContainer(BlockEntity be) {
        return be instanceof Container
                || be.getType() == BlockEntityType.ENDER_CHEST
                || be.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent();
    }

    /** Whether the way from the eye to one of its corners, or its middle, goes through a caveblock that is in sight. What is behind the caveblock hides nothing. */
    private static boolean seenThroughCaveblock(ClientLevel level, Vec3 eye, BlockPos target) {
        for (int i = 0; i < 9; i++) {
            Vec3 point = i == 8 ? Vec3.atCenterOf(target) : new Vec3(target.getX() + ((i & 1) == 0 ? 0.05 : 0.95), target.getY() + ((i & 2) == 0 ? 0.05 : 0.95), target.getZ() + ((i & 4) == 0 ? 0.05 : 0.95));
            if (firstBlock(level, eye, point, target)) return true;
        }
        return false;
    }

    private static boolean firstBlock(ClientLevel level, Vec3 eye, Vec3 point, BlockPos target) {
        return BlockGetter.traverseBlocks(eye, point, level, (world, pos) -> {
            if (pos.equals(target)) return false;
            BlockState state = world.getBlockState(pos);
            return state.is(ModTags.ENDIUM_CAVE_BLOCK) ? Boolean.TRUE : state.canOcclude() && state.isSolidRender(world, pos) ? Boolean.FALSE : null;
        }, world -> false);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || OUTLINES.isEmpty()) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();

        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();

        // a pale blue glow, then the edges
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (AABB box : OUTLINES) {
            AABB at = box.move(-cam.x, -cam.y, -cam.z);
            LevelRenderer.addChainedFilledBoxVertices(pose, buffer, at.minX, at.minY, at.minZ, at.maxX, at.maxY, at.maxZ, RED, GREEN, BLUE, 0.22F);
        }
        Tesselator.getInstance().end();
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.lineWidth(3F);
        buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        for (AABB box : OUTLINES) {
            LevelRenderer.renderLineBox(pose, buffer, box.move(-cam.x, -cam.y, -cam.z), RED, GREEN, BLUE, 1F);
        }
        Tesselator.getInstance().end();

        RenderSystem.lineWidth(1F);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
