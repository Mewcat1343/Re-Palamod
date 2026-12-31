package net.mew.repalamod.client.grinder;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mew.repalamod.content.grinder.GrinderStructure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/** Draws the blocks of the grinder, turning in a window or half transparent in the world. */
public final class GrinderModel {
    private static final BlockPos CENTER = new BlockPos(0, 0, 1);

    private GrinderModel() {}

    /** @param open from 0, the grinder as it is built, to 1, its three layers apart */
    public static void turning(GuiGraphics g, float x, float y, float size, float yaw, float pitch, float open) {
        PoseStack pose = g.pose();
        g.flush();
        pose.pushPose();
        pose.translate(x, y, 150);
        pose.scale(size, -size, size);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        Lighting.setupFor3DItems();
        MultiBufferSource.BufferSource buffers = g.bufferSource();
        GrinderStructure.parts(Direction.NORTH).forEach((at, state) -> {
            BlockPos from = at.subtract(CENTER);
            pose.pushPose();
            pose.translate(from.getX() - 0.5D, from.getY() * (1 + open * 0.9D) - 0.5D, from.getZ() - 0.5D);
            block(pose, buffers, state, LightTexture.FULL_BRIGHT);
            pose.popPose();
        });
        g.flush();
        pose.popPose();
    }

    /** A see-through block, a little smaller than a real one so that it never flickers inside it. */
    static void ghost(PoseStack pose, MultiBufferSource buffers, BlockState state, float alpha) {
        pose.pushPose();
        pose.translate(0.03D, 0.03D, 0.03D);
        pose.scale(0.94F, 0.94F, 0.94F);
        block(pose, type -> new Faded(buffers.getBuffer(Sheets.translucentCullBlockSheet()), alpha), state, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, BlockState state, int light) {
        if (state.is(Blocks.LAVA)) lava(pose, buffers.getBuffer(Sheets.solidBlockSheet()), light);
        else Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }

    /** A fluid has no model: six faces of its texture do. */
    private static void lava(PoseStack pose, VertexConsumer buffer, int light) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new net.minecraft.resources.ResourceLocation("block/lava_still"));
        for (Direction side : Direction.values()) {
            pose.pushPose();
            pose.translate(0.5D, 0.5D, 0.5D);
            pose.mulPose(side.getRotation());
            Matrix4f matrix = pose.last().pose();
            for (int i = 0; i < 4; i++) {
                float x = i == 0 || i == 3 ? -0.5F : 0.5F, z = i < 2 ? 0.5F : -0.5F;
                buffer.vertex(matrix, x, 0.44F, z).color(255, 255, 255, 255).uv(sprite.getU((x + 0.5F) * 16), sprite.getV((z + 0.5F) * 16))
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0, 1, 0).endVertex();
            }
            pose.popPose();
        }
    }

    /** Opens the layers for a while, once every ten seconds. */
    public static float opening(long millis) {
        float time = millis % 10_000L / 1000.0F;
        float part = time < 5 ? 0 : time < 6 ? time - 5 : time < 9 ? 1 : 10 - time;
        return part * part * (3 - 2 * part);
    }

    private record Faded(VertexConsumer inner, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            inner.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            inner.color(red, green, blue, Mth.floor(alpha * this.alpha));
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            inner.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            inner.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            inner.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            inner.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            inner.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            inner.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            inner.unsetDefaultColor();
        }
    }
}
