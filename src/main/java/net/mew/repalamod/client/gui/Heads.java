package net.mew.repalamod.client.gui;

import com.mojang.authlib.GameProfile;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

import java.util.HashMap;
import java.util.Map;

/** The faces of the players in the windows, even of those who are away: found by name, as the game does for the heads that are placed. */
public final class Heads {
    private static final Map<String, GameProfile> PROFILES = new HashMap<>();

    private Heads() {}

    public static ResourceLocation skin(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        PlayerInfo here = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(name);
        if (here != null) return here.getSkinLocation();
        GameProfile profile = PROFILES.get(name);
        if (profile == null) {
            if (PROFILES.size() > 200) PROFILES.clear();
            PROFILES.put(name, profile = new GameProfile(Util.NIL_UUID, name));
            SkullBlockEntity.updateGameprofile(new GameProfile(null, name), found -> minecraft.execute(() -> {
                if (found != null && found.isComplete()) PROFILES.put(name, found);
            }));
        }
        return profile.getId().equals(Util.NIL_UUID) ? DefaultPlayerSkin.getDefaultSkin(UUIDUtil.createOfflinePlayerUUID(name)) : minecraft.getSkinManager().getInsecureSkinLocation(profile);
    }

    public static void draw(GuiGraphics g, String name, int x, int y, int size) {
        PlayerFaceRenderer.draw(g, skin(name), x, y, size);
    }
}
