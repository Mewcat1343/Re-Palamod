package net.mew.repalamod.content.faction;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who a player fights for: a faction with its allies, or the player alone. */
public record Side(UUID id, String name) {
    public static Side of(ServerPlayer player) {
        Faction faction = Profiles.server().is(Toggle.FACTIONS) ? Factions.of(player.server).of(player) : null;
        return faction == null ? new Side(player.getUUID(), player.getGameProfile().getName()) : new Side(faction.id, faction.name);
    }

    /** The members and the allies of a faction hold together. */
    public static boolean together(ServerPlayer player, @Nullable UUID side) {
        if (side == null) return false;
        if (player.getUUID().equals(side) || of(player).id.equals(side)) return true;
        if (!Profiles.server().is(Toggle.FACTIONS)) return false;
        Factions factions = Factions.of(player.server);
        Faction own = factions.of(player);
        return own != null && factions.all().stream().anyMatch(other -> other.id.equals(side) && factions.allied(own, other));
    }
}
