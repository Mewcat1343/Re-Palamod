package net.mew.repalamod.content.fluid;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.function.Consumer;

/** A fluid that behaves like water, with its own textures and, optionally, coloured fog. */
public class ModFluidType extends FluidType {
    private final ResourceLocation still;
    private final ResourceLocation flowing;
    @Nullable
    private final Vector3f fog;
    private final int tint;

    public ModFluidType(String still, String flowing, @Nullable Vector3f fog) {
        this(RepalamodMod.id("block/" + still), RepalamodMod.id("block/" + flowing), fog, 0xFFFFFFFF);
    }

    /** The water of the game in another colour. */
    public ModFluidType(int color) {
        this(new ResourceLocation("block/water_still"), new ResourceLocation("block/water_flow"), null, 0xFF000000 | color);
    }

    private ModFluidType(ResourceLocation still, ResourceLocation flowing, @Nullable Vector3f fog, int tint) {
        super(FluidType.Properties.create()
                .fallDistanceModifier(0.0F).canExtinguish(true).supportsBoating(true).canHydrate(true)
                .motionScale(0.007D).rarity(Rarity.UNCOMMON)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH));
        this.still = still;
        this.flowing = flowing;
        this.fog = fog;
        this.tint = tint;
    }

    /** Called from the FluidType constructor: the fields are only read later, when the fluid is drawn. */
    @Override
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flowing;
            }

            @Override
            public int getTintColor() {
                return tint;
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                           float darkenWorldAmount, Vector3f fluidFogColor) {
                return fog == null ? fluidFogColor : new Vector3f(fog);
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick,
                                        float nearDistance, float farDistance, FogShape shape) {
                if (fog == null) return;
                RenderSystem.setShaderFogShape(FogShape.SPHERE);
                RenderSystem.setShaderFogStart(0.0F);
                RenderSystem.setShaderFogEnd(Math.min(48.0F, renderDistance));
            }
        });
    }
}
