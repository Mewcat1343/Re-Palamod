package net.mew.repalamod.client.corruption;

import com.mojang.blaze3d.systems.RenderSystem;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.corruption.Corruption;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The roots that grow from the corners of the screen, the monsters and the air of the corrupted land. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class CorruptionClient {
    private static final int WIDTH = 220, HEIGHT = 126;
    private static int level;
    /** Follows the level smoothly. */
    private static float shown;

    private CorruptionClient() {}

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
            g.drawString(minecraft.font, text, 6, height - 14, 0xE07BFF);
        }
    }

    private static void corner(GuiGraphics g, String name, int x, int y, int w, int h) {
        g.blit(RepalamodMod.id("textures/screens/corruption_overlay_" + name + ".png"), x, y, w, h, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        level = 0;
        shown = 0;
    }

    private static ResourceLocation skin(String name) {
        return RepalamodMod.id("textures/entities/" + name + ".png");
    }

    /** No sky: only a purple mist. */
    private static final class Mist extends DimensionSpecialEffects {
        private Mist() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return color;
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return true;
        }
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            Corruption.onLevel = value -> level = value;
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "corruption", CorruptionClient::render);
        }

        @SubscribeEvent
        public static void onEffects(RegisterDimensionSpecialEffectsEvent event) {
            event.register(RepalamodMod.id("corrupted_land"), new Mist());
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
