package net.mew.repalamod.content.faction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A group of players and its land. Changed only by {@link Factions}, which saves it. */
public final class Faction {
    public enum Rank { MEMBER, OFFICER, LEADER }

    public record Claim(ResourceKey<Level> dimension, int x, int z) {
        public static Claim of(Level level, BlockPos pos) {
            ChunkPos chunk = new ChunkPos(pos);
            return new Claim(level.dimension(), chunk.x, chunk.z);
        }

        public Claim offset(int dx, int dz) {
            return new Claim(dimension, x + dx, z + dz);
        }

        Claim[] around() {
            return new Claim[] {offset(1, 0), offset(-1, 0), offset(0, 1), offset(0, -1)};
        }
    }

    public final UUID id;
    public final String name;
    final Map<UUID, Rank> members = new LinkedHashMap<>();
    final Set<Claim> claims = new LinkedHashSet<>();
    /** The factions this one wants as allies. An alliance needs both sides. */
    final Set<UUID> friends = new HashSet<>();
    /** Not saved: an invitation ends with the session. */
    final Set<UUID> invited = new HashSet<>();
    @Nullable
    GlobalPos home;
    final FactionChest chest = new FactionChest();
    /** Money that the members put together. */
    long bank;
    private int experience;

    Faction(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public Map<UUID, Rank> members() {
        return Map.copyOf(members);
    }

    public String name() {
        return name;
    }

    public Set<Claim> claims() {
        return Set.copyOf(claims);
    }

    @Nullable
    public GlobalPos home() {
        return home;
    }

    public static final int TOP_LEVEL = 10;

    /** All the experience needed for a level: 0, 200, 600, 1200 ... 9000. */
    public static int needed(int level) {
        return 100 * level * (level - 1);
    }

    public int level() {
        int level = 1;
        while (level < TOP_LEVEL && experience >= needed(level + 1)) level++;
        return level;
    }

    public int experience() {
        return experience;
    }

    public long bank() {
        return bank;
    }

    void earn(int points) {
        experience = Math.min(needed(TOP_LEVEL), experience + points);
    }

    /** Name of the scoreboard team: friendly fire and the gadgets already follow teams. */
    String team() {
        return "rp_" + id.toString().substring(0, 13);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        ListTag memberList = new ListTag(), claimList = new ListTag(), friendList = new ListTag();
        members.forEach((player, rank) -> {
            CompoundTag member = new CompoundTag();
            member.putUUID("Player", player);
            member.putString("Rank", rank.name());
            memberList.add(member);
        });
        for (Claim claim : claims) claimList.add(StringTag.valueOf(claim.dimension.location() + " " + claim.x + " " + claim.z));
        friends.forEach(friend -> friendList.add(NbtUtils.createUUID(friend)));
        tag.put("Members", memberList);
        tag.put("Claims", claimList);
        tag.put("Friends", friendList);
        if (home != null) {
            tag.putString("HomeDimension", home.dimension().location().toString());
            tag.put("Home", NbtUtils.writeBlockPos(home.pos()));
        }
        tag.putLong("Bank", bank);
        tag.putInt("Experience", experience);
        return chest.save(tag);
    }

    static Faction load(CompoundTag tag) {
        Faction faction = new Faction(tag.getUUID("Id"), tag.getString("Name"));
        for (Tag entry : tag.getList("Members", Tag.TAG_COMPOUND)) {
            CompoundTag member = (CompoundTag) entry;
            faction.members.put(member.getUUID("Player"), Rank.valueOf(member.getString("Rank")));
        }
        for (Tag entry : tag.getList("Claims", Tag.TAG_STRING)) {
            String[] parts = entry.getAsString().split(" ");
            faction.claims.add(new Claim(dimension(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
        }
        for (Tag entry : tag.getList("Friends", Tag.TAG_INT_ARRAY)) faction.friends.add(NbtUtils.loadUUID(entry));
        if (tag.contains("Home")) faction.home = GlobalPos.of(dimension(tag.getString("HomeDimension")), NbtUtils.readBlockPos(tag.getCompound("Home")));
        faction.bank = tag.getLong("Bank");
        faction.experience = tag.getInt("Experience");
        faction.chest.load(tag);
        return faction;
    }

    private static ResourceKey<Level> dimension(String id) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(id));
    }
}
