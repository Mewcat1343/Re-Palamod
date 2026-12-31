package net.mew.repalamod.content.portal;

import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Which portal leads where. One portal has one other end. */
public final class PortalLinks extends SavedData {
    private static final String NAME = "repalamod_portals";
    private final Map<GlobalPos, GlobalPos> ends = new HashMap<>();

    public static PortalLinks of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(PortalLinks::load, PortalLinks::new, NAME);
    }

    @Nullable
    public GlobalPos other(GlobalPos portal) {
        return ends.get(portal);
    }

    /** The former ends of both are left alone. */
    public void link(GlobalPos a, GlobalPos b) {
        unlink(a);
        unlink(b);
        ends.put(a, b);
        ends.put(b, a);
        setDirty();
    }

    private void unlink(GlobalPos portal) {
        GlobalPos other = ends.remove(portal);
        if (other != null) ends.remove(other);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        ends.forEach((from, to) -> {
            // each pair once
            if (from.toString().compareTo(to.toString()) > 0) return;
            CompoundTag link = new CompoundTag();
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, from).result().ifPresent(value -> link.put("From", value));
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, to).result().ifPresent(value -> link.put("To", value));
            list.add(link);
        });
        tag.put("Links", list);
        return tag;
    }

    private static PortalLinks load(CompoundTag tag) {
        PortalLinks links = new PortalLinks();
        for (Tag entry : tag.getList("Links", Tag.TAG_COMPOUND)) {
            CompoundTag link = (CompoundTag) entry;
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, link.get("From")).result().ifPresent(from ->
                    GlobalPos.CODEC.parse(NbtOps.INSTANCE, link.get("To")).result().ifPresent(to -> {
                        links.ends.put(from, to);
                        links.ends.put(to, from);
                    }));
        }
        return links;
    }
}
