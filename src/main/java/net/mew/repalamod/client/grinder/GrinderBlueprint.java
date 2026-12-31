package net.mew.repalamod.client.grinder;

import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.block.Multiblock;
import net.mew.repalamod.content.grinder.GrinderBlock;
import net.mew.repalamod.content.grinder.GrinderStructure;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The ghost of a machine of several blocks in the world, for its player only. It follows the crosshair until a right click sets it down;
 * the blocks then replace it one by one, and those that are not the right ones are shown in red.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class GrinderBlueprint {
    private static final double FAR = 64.0D;
    private static final int WIDTH = 124;

    private static boolean held;
    private static Multiblock shape = GrinderStructure.SHAPE;
    private static BlockPos grinder;
    private static Direction front = Direction.NORTH;
    private static ResourceKey<Level> world;

    /** Puts the ghost away, in hand or set down. */
    public static final KeyMapping KEY = new KeyMapping("key.repalamod.blueprint", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.repalamod");

    private GrinderBlueprint() {}

    /** What can be done now, for the panel above the hotbar. */
    public static List<Component> hints() {
        if (!active()) return List.of();
        Minecraft minecraft = Minecraft.getInstance();
        Component key = Component.literal("[").append(KEY.getTranslatedKeyMessage()).append("]").withStyle(ChatFormatting.RED);
        Component off = Component.translatable("hud.repalamod.blueprint.off", key);
        if (!held) return minecraft.level != null && minecraft.level.dimension() == world ? List.of(off) : List.of();
        return List.of(Component.translatable("hud.repalamod.blueprint.set", Component.literal("[").append(minecraft.options.keyUse.getTranslatedKeyMessage()).append("]").withStyle(ChatFormatting.GREEN)), off);
    }

    public static boolean shows(Multiblock wanted) {
        return active() && shape == wanted;
    }

    public static boolean active() {
        return held || grinder != null;
    }

    /** From the button with the eye: takes the ghost in hand, or puts it away. */
    public static void toggle(Multiblock wanted) {
        boolean show = !shows(wanted);
        clear();
        shape = wanted;
        held = show;
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(null);
        if (minecraft.player != null && !show) minecraft.player.displayClientMessage(Component.translatable("message.repalamod.blueprint.off"), true);
    }

    /** Around a machine which is already there. */
    public static void show(Multiblock wanted, BlockPos pos, Direction side) {
        shape = wanted;
        held = false;
        set(pos, side);
    }

    public static void clear() {
        held = false;
        grinder = null;
    }

    private static void set(BlockPos pos, Direction side) {
        grinder = pos.immutable();
        front = side;
        world = Minecraft.getInstance().level.dimension();
    }

    /** The block of the machine stands in the middle of the front, one block above the ground. */
    private static BlockPos aimed(Minecraft minecraft) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos base = minecraft.level.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        return base.above();
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!held || minecraft.player == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isAttack()) {
            clear();
            minecraft.player.displayClientMessage(Component.translatable("message.repalamod.blueprint.off"), true);
            return;
        }
        BlockPos pos = aimed(minecraft);
        if (!event.isUseItem() || pos == null) return;
        held = false;
        set(pos, minecraft.player.getDirection().getOpposite());
        minecraft.player.playSound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 0.8F, 1.0F);
        minecraft.player.displayClientMessage(Component.translatable("message.repalamod.blueprint.set"), true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || !active()) return;
        while (KEY.consumeClick()) {
            clear();
            if (minecraft.player != null) minecraft.player.displayClientMessage(Component.translatable("message.repalamod.blueprint.off"), true);
            return;
        }
        if (minecraft.level == null || minecraft.player == null) {
            clear();
        } else if (grinder != null && minecraft.level.dimension() == world && minecraft.level.getBlockState(grinder).is(shape.machine().get()) && shape.isValid(minecraft.level, grinder)) {
            clear();
            minecraft.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.2F);
            minecraft.player.displayClientMessage(Component.translatable("message.repalamod.blueprint.done", shape.machine().get().getName()), true);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !active() || minecraft.level == null || minecraft.player == null) return;
        BlockPos corner = held ? aimed(minecraft) : grinder;
        if (corner == null || !held && minecraft.level.dimension() != world) return;
        Vec3 eye = event.getCamera().getPosition();
        if (eye.distanceToSqr(Vec3.atCenterOf(corner)) > FAR * FAR) return;
        Direction side = held ? minecraft.player.getDirection().getOpposite() : front;
        float alpha = 0.6F + 0.12F * Mth.sin(net.minecraft.Util.getMillis() / 300.0F);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        shape.parts(side).forEach((offset, state) -> {
            BlockPos pos = corner.offset(offset);
            BlockState there = minecraft.level.getBlockState(pos);
            if (Multiblock.isPart(there, state)) return;
            if (!there.canBeReplaced()) {
                LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), new AABB(pos).inflate(0.004D).move(-eye.x, -eye.y, -eye.z), 1.0F, 0.15F, 0.1F, 1.0F);
                return;
            }
            pose.pushPose();
            pose.translate(pos.getX() - eye.x, pos.getY() - eye.y, pos.getZ() - eye.z);
            GrinderModel.ghost(pose, buffers, state, alpha);
            pose.popPose();
        });
        buffers.endBatch(Sheets.translucentCullBlockSheet());
        buffers.endBatch(RenderType.lines());
    }

    /** What is still to be placed, on the right of the screen. */
    private static void renderList(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (grinder == null || minecraft.level == null || minecraft.level.dimension() != world || minecraft.options.hideGui || minecraft.options.renderDebug) return;
        Map<net.minecraft.world.item.Item, Integer> missing = new LinkedHashMap<>();
        int wrong = 0;
        for (var part : shape.parts(front).entrySet()) {
            BlockState there = minecraft.level.getBlockState(grinder.offset(part.getKey()));
            if (Multiblock.isPart(there, part.getValue())) continue;
            if (!there.canBeReplaced()) wrong++;
            missing.merge(part.getValue().getFluidState().isEmpty() ? part.getValue().getBlock().asItem() : shape.bucket().get(), 1, Integer::sum);
        }
        int rows = missing.size() + (wrong > 0 ? 1 : 0), h = 32 + 18 * rows, x = width - WIDTH - 8, y = (height - h) / 2;
        PaladiumGui.frame(g, x, y, WIDTH, h);
        PaladiumWidgets.fitted(g, shape.machine().get().getName(), x + 11, y + 13, WIDTH - 24, PaladiumGui.RED);
        int row = y + 23;
        for (var entry : missing.entrySet()) {
            ItemStack stack = new ItemStack(entry.getKey());
            g.renderItem(stack, x + 9, row);
            PaladiumGui.label(g, Component.literal(entry.getValue() + " x"), x + 30, row + 5, PaladiumGui.WHITE);
            int left = minecraft.player.getInventory().countItem(entry.getKey());
            PaladiumGui.label(g, Component.translatable("screen.repalamod.blueprint.have", left), x + 62, row + 5, left >= entry.getValue() ? PaladiumGui.GREEN : PaladiumGui.MUTED);
            row += 18;
        }
        if (wrong > 0) PaladiumGui.label(g, Component.translatable("screen.repalamod.blueprint.wrong", wrong), x + 10, row + 5, PaladiumGui.ORANGE);
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("grinder_blueprint", GrinderBlueprint::renderList);
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            GrinderBlock.onIncomplete = (pos, player) -> show(GrinderStructure.SHAPE, pos, player.getDirection().getOpposite());
            Multiblock.onIncomplete = GrinderBlueprint::show;
        }
    }
}
