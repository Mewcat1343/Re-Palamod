package net.mew.repalamod.content.portal;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** The metal of the frame decides how far the other end may be. */
public enum PortalMetal implements StringRepresentable {
    AMETHYST(1_000, 0xB45CFF), TITANE(5_000, 0xB9C4CF), PALADIUM(20_000, 0xFF7A2A), ENDIUM(Integer.MAX_VALUE, 0x4A55FF);

    /** In blocks. Endium also crosses the dimensions. */
    public final int range;
    public final int color;

    PortalMetal(int range, int color) {
        this.range = range;
        this.color = color;
    }

    public boolean crossesDimensions() {
        return this == ENDIUM;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
