package net.mew.repalamod.client.corruption;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.corruption.Corruption;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import org.jetbrains.annotations.Nullable;

/** The alert that opens the event, the mist of the land, the roots that grow from the corners of the screen, and the monsters. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class CorruptionClient {
    private static final int WIDTH = 220, HEIGHT = 126, ALERT = 100;
    private static int level;
    /** Follows the level smoothly. */
    private static float shown;
    /** How deep one is in the mist of the corrupted biome, from 0 to 1, now and a tick before. */
    private static float mist, lastMist;
    private static final float[] MIST = {0.31F, 0.08F, 0.47F};
    private static final float MIST_NEAR = 2, MIST_FAR = 76;
    /** Ticks the alert has been on screen, or -1. */
    private static int alert = -1;
    private static boolean active;
    @Nullable
    private static ClientLevel world;

    private static final Set<UUID> STAINED = new HashSet<>();

    private CorruptionClient() {}

    /** The stains left by a death on the corrupted land, over the skin. */
    private static final class StainLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private static final RenderType STAINS = RenderType.entityTranslucent(RepalamodMod.id("textures/entities/corrupted_stains.png"));

        private StainLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbs, float speed, float partialTick, float age, float yaw, float pitch) {
            if (player.isInvisible() || !STAINED.contains(player.getUUID())) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(STAINS), light, LivingEntityRenderer.getOverlayCoords(player, 0), 1, 1, 1, 1);
        }
    }

    private static float mist(double partialTick) {
        return Mth.lerp((float) partialTick, lastMist, mist);
    }

    /** The purple mist that closes in as soon as one enters the land. Blindness, water and lava keep theirs. */
    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float part = mist(event.getPartialTick());
        if (part <= 0 || event.getType() != FogType.NONE) return;
        event.setNearPlaneDistance(Mth.lerp(part, event.getNearPlaneDistance(), Math.min(MIST_NEAR, event.getNearPlaneDistance())));
        event.setFarPlaneDistance(Mth.lerp(part, event.getFarPlaneDistance(), Math.min(MIST_FAR, event.getFarPlaneDistance())));
        event.setCanceled(true);
    }

    /** Darker at night, but never black. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float part = mist(event.getPartialTick());
        if (part <= 0 || event.getCamera().getFluidInCamera() != FogType.NONE || world == null) return;
        float light = 0.45F + 0.55F * Mth.clamp(world.getSkyDarken((float) event.getPartialTick()), 0, 1);
        event.setRed(Mth.lerp(part * 0.9F, event.getRed(), MIST[0] * light));
        event.setGreen(Mth.lerp(part * 0.9F, event.getGreen(), MIST[1] * light));
        event.setBlue(Mth.lerp(part * 0.9F, event.getBlue(), MIST[2] * light));
    }

    /** The whole view turns purple, under everything else. */
    private static void renderTint(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        int alpha = Math.round(mist(partialTick) * 52);
        if (alpha <= 0) return;
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.fill(0, 0, width, height, alpha << 24 | 0x7A1FC0);
        RenderSystem.enableDepthTest();
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        shown += (level - shown) * 0.05F;
        if (shown < 0.5F && level == 0 || minecraft.options.hideGui) return;
        float part = Mth.clamp(shown / Corruption.FULL, 0, 1), pulse = level >= Corruption.FULL ? 0.85F + 0.15F * Mth.sin(gui.getGuiTicks() * 0.25F) : 1;
        int w = Math.round(width * (0.18F + 0.32F * part)), h = Math.round(height * (0.2F + 0.3F * part));
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, (0.35F + 0.6F * part) * pulse);
        corner(g, "tl", 0, 0, w, h);
        corner(g, "tr", width - w, 0, w, h);
        corner(g, "bl", 0, height - h, w, h);
        corner(g, "br", width - w, height - h, w, h);
        g.setColor(1, 1, 1, 1);
        if (!minecraft.options.renderDebug) {
            Component text = Component.translatable("corruption.repalamod.level", level);
            g.blit(RepalamodMod.id("textures/screens/corruption_icon.png"), 5, height - 41, 14, 14, 0, 0, 1, 1, 1, 1);
            g.drawString(minecraft.font, text, 22, height - 38, 0xE07BFF);
        }
    }

    /** Paladium's own red alert: it closes on the screen, stays, and opens again. */
    private static void renderAlert(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        if (alert < 0) return;
        float time = alert + partialTick, part = Mth.clamp(Math.min(time, ALERT - time) / 10.0F, 0, 1);
        part = 1 - (1 - part) * (1 - part);
        int top = width * 461 / 1920, bottom = width * 440 / 1920;
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, 0.6F * part);
        whole(g, "background", 0, 0, width, height);
        g.setColor(1, 1, 1, 1);
        whole(g, "top", 0, Math.round(-top * (1 - part)), width, top);
        whole(g, "bottom", 0, height - Math.round(bottom * part), width, bottom);
    }

    private static void whole(GuiGraphics g, String name, int x, int y, int w, int h) {
        g.blit(RepalamodMod.id("textures/screens/alert_" + name + ".png"), x, y, w, h, 0, 0, 1, 1, 1, 1);
    }

    /** The panel, or the server, may switch the event at any time. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || minecraft.level == null || minecraft.isPaused()) return;
        boolean now = Corruption.active(minecraft.level);
        if (now && !active && minecraft.level == world) {
            alert = 0;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.RAID_HORN.value(), 1, 1));
        }
        active = now;
        world = minecraft.level;
        if (alert >= 0 && ++alert >= ALERT) alert = -1;
        lastMist = mist;
        boolean there = minecraft.level.getBiome(minecraft.gameRenderer.getMainCamera().getBlockPosition()).is(Corruption.BIOME);
        mist = Mth.clamp(mist + (there ? 0.035F : -0.05F), 0, 1);
    }

    private static void corner(GuiGraphics g, String name, int x, int y, int w, int h) {
        g.blit(RepalamodMod.id("textures/screens/corruption_overlay_" + name + ".png"), x, y, w, h, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        level = 0;
        shown = mist = lastMist = 0;
        alert = -1;
        world = null;
        STAINED.clear();
    }

    private static ResourceLocation skin(String name) {
        return RepalamodMod.id("textures/entities/" + name + ".png");
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            Corruption.onLevel = value -> level = value;
            Corruption.onStain = (player, on) -> {
                if (on) STAINED.add(player);
                else STAINED.remove(player);
            };
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "corruption_tint", CorruptionClient::renderTint);
            event.registerAbove(RepalamodMod.id("corruption_tint"), "corruption", CorruptionClient::render);
            event.registerAboveAll("corruption_alert", CorruptionClient::renderAlert);
        }

        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new StainLayer(renderer));
        }

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.CORRUPTED_ZOMBIE.get(), context -> new ZombieRenderer(context) {
                @Override
                public ResourceLocation getTextureLocation(Zombie zombie) {
                    return skin("corrupted_zombie");
                }
            });
            event.registerEntityRenderer(ModEntities.CORRUPTED_SKELETON.get(), context -> new SkeletonRenderer(context, ModelLayers.SKELETON, ModelLayers.SKELETON_INNER_ARMOR, ModelLayers.SKELETON_OUTER_ARMOR) {
                @Override
                public ResourceLocation getTextureLocation(AbstractSkeleton skeleton) {
                    return skin("corrupted_skeleton");
                }
            });
            event.registerEntityRenderer(ModEntities.CORRUPTED_SLIME.get(), context -> new SlimeRenderer(context) {
                @Override
                public ResourceLocation getTextureLocation(Slime slime) {
                    return skin("corruptslime");
                }
            });
        }
    }
}
