package net.mew.repalamod.client.effect;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModEffects;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the effects of the mod change for the player who has them: the view and the keys. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class EffectClient {
    private static final ResourceLocation BLUR = new ResourceLocation("shaders/post/blur.json"), GRAY = new ResourceLocation("shaders/post/desaturate.json");
    private static Cow cow;

    private EffectClient() {}

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.UPSIDE_DOWN.get())) event.setRoll(event.getRoll() + 180.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKeys(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        if (event.getEntity().hasEffect(ModEffects.PARALYSIS.get())) {
            input.forwardImpulse = input.leftImpulse = 0;
            input.jumping = false;
            return;
        }
        if (event.getEntity().hasEffect(ModEffects.INVERSION.get())) {
            input.forwardImpulse = -input.forwardImpulse;
            input.leftImpulse = -input.leftImpulse;
            boolean jump = input.jumping;
            input.jumping = input.shiftKeyDown;
            input.shiftKeyDown = jump;
        }
        if (event.getEntity().hasEffect(ModEffects.BUNNY.get())) input.jumping = true;
        if (event.getEntity().hasEffect(ModEffects.NO_JUMP.get())) input.jumping = false;
        if (event.getEntity().hasEffect(ModEffects.NO_FORWARD.get())) input.forwardImpulse = Math.min(0, input.forwardImpulse);
    }

    /** The others are not told what the player wears: see EffectEvents. */
    @SubscribeEvent
    public static void onPlayer(RenderPlayerEvent.Pre event) {
        if (event.getEntity().hasEffect(ModEffects.TRUE_INVISIBILITY.get())) event.setCanceled(true);
        else if (event.getEntity().hasEffect(ModEffects.COW.get())) {
            event.setCanceled(true);
            cow(event);
        }
    }

    private static void cow(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (cow == null || cow.level() != player.level()) cow = EntityType.COW.create(player.level());
        if (cow == null) return;
        cow.yBodyRot = player.yBodyRot;
        cow.yBodyRotO = player.yBodyRotO;
        cow.yHeadRot = player.yHeadRot;
        cow.yHeadRotO = player.yHeadRotO;
        cow.setXRot(player.getXRot());
        cow.xRotO = player.xRotO;
        if (cow.tickCount != player.tickCount) cow.walkAnimation.update(player.walkAnimation.speed(), 1.0F);
        cow.tickCount = player.tickCount;
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(cow).render(cow, player.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    /** The shaders of the game, on and off with the effect. Another one, such as that of a creeper, is left alone. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || game.player == null) return;
        ResourceLocation wanted = game.player.hasEffect(ModEffects.BLURRY.get()) ? BLUR : game.player.hasEffect(ModEffects.SILENT_FILM.get()) ? GRAY : null;
        PostChain now = game.gameRenderer.currentEffect();
        boolean ours = now != null && (now.getName().equals(BLUR.toString()) || now.getName().equals(GRAY.toString()));
        if (wanted == null ? ours : now == null || ours && !now.getName().equals(wanted.toString())) {
            if (wanted == null) game.gameRenderer.shutdownEffect();
            else game.gameRenderer.loadEffect(wanted);
        }
        if (game.player.hasEffect(ModEffects.THIRD_PERSON.get()) && game.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) game.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    }

    /** Under the bars, so that they can still be read. */
    @SubscribeEvent
    public static void onOverlay(RenderGuiEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getActiveEffects().isEmpty()) return;
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (player.hasEffect(ModEffects.ROSE_VIEW.get())) graphics.fill(0, 0, width, height, 0x60FF5AB4);
        if (player.hasEffect(ModEffects.EYE_PATCH.get())) graphics.fill(0, 0, width / 2, height, 0xFF000000);
        if (player.hasEffect(ModEffects.MISSING_TEXTURES.get())) for (int x = 0; x < width; x += 16) for (int y = 0; y < height; y += 16)
            graphics.fill(x, y, x + 16, y + 16, (x + y) / 16 % 2 == 0 ? 0x70F800F8 : 0x70000000);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.TRUE_INVISIBILITY.get())) event.setCanceled(true);
    }
}
