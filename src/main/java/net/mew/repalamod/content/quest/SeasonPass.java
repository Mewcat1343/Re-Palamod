package net.mew.repalamod.content.quest;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Thirty steps to climb each month with what one does: quests, contracts, expeditions, events and outposts. The gifts are
 * in {@code data/repalamod/repalamod_pass/season.json}, so that a data pack can change them.
 */
public final class SeasonPass extends SavedData {
    /** The points between two steps, and the most steps a file may give. */
    public static final int STEP = 80, MOST = 30;
    private static final String FILE = "repalamod_pass";

    /** An item, and money where there is some: without the economy the item alone has to be worth it. */
    public record Gift(ItemStack item, long money) {
        Gift(FriendlyByteBuf buffer) {
            this(buffer.readItem(), buffer.readVarLong());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeItem(item).writeVarLong(money);
        }
    }

    /** {@code taken} has one bit for each step; {@code days} are those left, today included. */
    public record View(int points, int taken, int days, List<Gift> gifts, Component message) {
        public View(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readInt(), buffer.readVarInt(), buffer.readList(Gift::new), buffer.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(points).writeInt(taken);
            buffer.writeVarInt(days).writeCollection(gifts, (b, gift) -> gift.write(b));
            buffer.writeComponent(message);
        }

        public boolean reached(int step) {
            return points >= (step + 1) * STEP;
        }

        public boolean taken(int step) {
            return (taken >> step & 1) != 0;
        }

        public boolean ready() {
            for (int i = 0; i < gifts.size(); i++) if (reached(i) && !taken(i)) return true;
            return false;
        }
    }

    private static final class Climb {
        private int season, points, taken;
    }

    private static volatile List<Gift> gifts = List.of();
    private final Map<UUID, Climb> climbs = new HashMap<>();

    public static SeasonPass of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SeasonPass::load, SeasonPass::new, FILE);
    }

    /** What a player does well counts for them and for their faction. */
    public static void earn(ServerPlayer player, int points) {
        Factions.earn(player, points);
        if (Profiles.server().is(Toggle.SEASON_PASS)) of(player.server).add(player, points, Quests.now());
    }

    void add(ServerPlayer player, int points, long now) {
        Climb climb = climb(player.getUUID(), now);
        int before = climb.points / STEP, most = gifts.size() * STEP;
        climb.points = Math.min(most, climb.points + Math.max(0, points));
        setDirty();
        int step = climb.points / STEP;
        if (step == before) return;
        player.sendSystemMessage(Component.translatable("pass.repalamod.step", step, gifts.size()).withStyle(ChatFormatting.GOLD));
        if (step == gifts.size()) Milestones.reach(player, "season_pass");
    }

    /** That of this month: the points and the gifts left of another one are gone. */
    private Climb climb(UUID player, long now) {
        LocalDate day = LocalDate.ofEpochDay(Math.floorDiv(now, Quests.DAY));
        int season = day.getYear() * 12 + day.getMonthValue();
        Climb climb = climbs.computeIfAbsent(player, id -> new Climb());
        if (climb.season != season) {
            climb.season = season;
            climb.points = climb.taken = 0;
            setDirty();
        }
        return climb;
    }

    // --- The page ----------------------------------------------------------------------------------------------------

    public View answer(ServerPlayer player, Ask ask) {
        return answer(player, ask, Quests.now());
    }

    /** TAKE gives everything that is ready. */
    View answer(ServerPlayer player, Ask ask, long now) {
        Climb climb = climb(player.getUUID(), now);
        Component message = CommonComponents.EMPTY;
        if (ask.action() == Action.TAKE) {
            int count = 0;
            long money = 0;
            for (int i = 0; i < gifts.size(); i++) {
                if (climb.points < (i + 1) * STEP || (climb.taken >> i & 1) != 0) continue;
                climb.taken |= 1 << i;
                count++;
                money += gifts.get(i).money;
                ItemStack item = gifts.get(i).item.copy();
                if (!item.isEmpty() && !player.getInventory().add(item)) player.drop(item, false);
            }
            if (Economy.on() && money > 0) Economy.of(player.server).change(player, money);
            if (count > 0) {
                setDirty();
                message = Component.translatable("pass.repalamod.taken", count).withStyle(ChatFormatting.GREEN);
            }
        }
        LocalDate day = LocalDate.ofEpochDay(Math.floorDiv(now, Quests.DAY));
        List<Gift> shown = Economy.on() ? gifts : gifts.stream().map(gift -> new Gift(gift.item, 0)).toList();
        return new View(climb.points, climb.taken, day.lengthOfMonth() - day.getDayOfMonth() + 1, shown, message);
    }

    // --- The gifts ---------------------------------------------------------------------------------------------------

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
    private static final class Reader extends SimpleJsonResourceReloadListener {
        private Reader() {
            super(new Gson(), "repalamod_pass");
        }

        @SubscribeEvent
        public static void onReload(AddReloadListenerEvent event) {
            event.addListener(new Reader());
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            List<Gift> read = new ArrayList<>();
            JsonElement file = files.get(new ResourceLocation(RepalamodMod.MODID, "season"));
            try {
                if (file != null) for (JsonElement each : GsonHelper.getAsJsonArray(GsonHelper.convertToJsonObject(file, "season"), "gifts")) {
                    JsonObject gift = GsonHelper.convertToJsonObject(each, "gift");
                    Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(gift, "item")));
                    if (item == null || item == Items.AIR) throw new IllegalArgumentException("unknown item " + gift.get("item"));
                    int count = Math.max(1, Math.min(item.getMaxStackSize(), GsonHelper.getAsInt(gift, "count", 1)));
                    if (read.size() < MOST) read.add(new Gift(new ItemStack(item, count), Math.max(0, GsonHelper.getAsLong(gift, "money", 0))));
                }
            } catch (RuntimeException error) {
                RepalamodMod.LOGGER.error("The season pass is not readable: {}", error.getMessage());
            }
            gifts = List.copyOf(read);
        }
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        climbs.forEach((id, climb) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putInt("Season", climb.season);
            saved.putInt("Points", climb.points);
            saved.putInt("Taken", climb.taken);
            list.add(saved);
        });
        tag.put("Players", list);
        return tag;
    }

    public static SeasonPass load(CompoundTag tag) {
        SeasonPass pass = new SeasonPass();
        for (Tag entry : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Climb climb = new Climb();
            climb.season = saved.getInt("Season");
            climb.points = Math.max(0, saved.getInt("Points"));
            climb.taken = saved.getInt("Taken");
            pass.climbs.put(saved.getUUID("Player"), climb);
        }
        return pass;
    }
}
