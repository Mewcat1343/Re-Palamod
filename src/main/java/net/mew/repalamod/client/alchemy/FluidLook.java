package net.mew.repalamod.client.alchemy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import java.util.HashMap;
import java.util.Map;

/** The mean colour of a liquid, for the glass that holds it. */
public final class FluidLook {
    private static final Map<Fluid, Integer> COLORS = new HashMap<>();

    private FluidLook() {}

    public static int color(FluidStack fluid) {
        return fluid.isEmpty() ? -1 : COLORS.computeIfAbsent(fluid.getFluid(), key -> mean(fluid));
    }

    private static int mean(FluidStack fluid) {
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(look.getStillTexture(fluid));
        int tint = look.getTintColor(fluid), pixels = sprite.contents().width() * sprite.contents().height(), color = 0;
        // the pixels are written alpha, blue, green, red
        for (int shift = 0; shift <= 16; shift += 8) {
            long sum = 0;
            for (int i = 0; i < pixels; i++) sum += sprite.getPixelRGBA(0, i % sprite.contents().width(), i / sprite.contents().width()) >> 16 - shift & 255;
            // the water of the game is drawn in grey for its tint: brighter, the colour stays its own
            color |= (int) Math.min(255, sum / pixels * (tint >> shift & 255) / (tint == -1 ? 255 : 180)) << shift;
        }
        return color;
    }
}
