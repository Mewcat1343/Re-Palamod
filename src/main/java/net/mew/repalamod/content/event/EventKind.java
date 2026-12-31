package net.mew.repalamod.content.event;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.BossEvent;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** What can happen somewhere in the overworld, for everybody. */
public enum EventKind implements StringRepresentable {
    /** A crate falls from the sky; its guards must die before it opens. */
    SUPPLY(BossEvent.BossBarColor.YELLOW),
    /** A burning rock with ores in it, and a core to dig out. */
    METEOR(BossEvent.BossBarColor.RED),
    /** A flag: whoever stays alone around it long enough wins. */
    HILL(BossEvent.BossBarColor.BLUE),
    /** A totem to strike down; the last blow wins. */
    TOTEM(BossEvent.BossBarColor.GREEN),
    /** An egg to take and to keep; whoever beats its holder takes it. */
    EGG(BossEvent.BossBarColor.PURPLE);

    public final BossEvent.BossBarColor color;

    EventKind(BossEvent.BossBarColor color) {
        this.color = color;
    }

    public ResourceLocation loot() {
        return RepalamodMod.id("gameplay/event/" + getSerializedName());
    }

    @Nullable
    public static EventKind byName(String name) {
        for (EventKind kind : values()) if (kind.getSerializedName().equals(name)) return kind;
        return null;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
