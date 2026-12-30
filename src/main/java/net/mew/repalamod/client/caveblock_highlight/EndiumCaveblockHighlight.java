package net.mew.repalamod.client.caveblock_highlight;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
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
    private static final TagKey<Block> CAVEBLOCK =
            TagKey.create(Registries.BLOCK, new ResourceLocation("repalamod", "endium_cave_block"));
    private static final int RANGE = 32;
    private static final int REFRESH_TICKS = 10;
    private static final int MAX_OUTLINES = 256;
    private static final float RED = 0x7A / 255F, GREEN = 0x5C / 255F, BLUE = 1F;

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

    private static boolean seenThroughCaveblock(ClientLevel level, Vec3 eye, BlockPos target) {
        Vec3 delta = Vec3.atCenterOf(target).subtract(eye);
        int steps = Math.max(1, (int) Math.ceil(delta.length() / 0.25D));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        boolean throughCaveblock = false;
        for (int i = 0; i <= steps; i++) {
            Vec3 p = eye.add(delta.scale(i / (double) steps));
            cursor.set(p.x, p.y, p.z);
            if (cursor.equals(target)) continue;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) continue;
            if (state.is(CAVEBLOCK)) {
                throughCaveblock = true;
            } else if (state.canOcclude()) {
                return false;
            }
        }
        return throughCaveblock;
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
        RenderSystem.lineWidth(2.5F);

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        for (AABB box : OUTLINES) {
            LevelRenderer.renderLineBox(pose, buffer, box.move(-cam.x, -cam.y, -cam.z), RED, GREEN, BLUE, 1F);
        }
        Tesselator.getInstance().end();

        RenderSystem.lineWidth(1F);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}