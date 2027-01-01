package net.mew.repalamod.content.expedition;

import net.minecraft.world.item.Item;
import net.mew.repalamod.content.armor.AntiqueArmorItem;
import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.dungeon.DungeonStructure;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Card;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.OfferKind;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** One team shut in a dungeon, from the first wave to the guardian. The trials follow one another in the same hall, as the team chooses them. */
public final class ExpeditionRun {
    /** The sizes, from small to gigantic, and the one of a world without them. */
    public static final int DIFFICULTIES = 4, PLAIN = 2;
    /** In each chest, for each size. */
    private static final int[] PRIZES = {3, 4, 5, 7};
    private static final int[] ROOMS = {3, 4, 5, 6};
    enum Phase { ENTER, PLAY, CHOICE, END }

    /** What the merchant sells, with its price in shards. */
    public enum Goods {
        CARE(8), BOOST(18), LIFE(25);

        public final int price;

        Goods(int price) {
            this.price = price;
        }
    }

    private static final UUID HEALTH = UUID.fromString("6d3c5c2e-6a0f-4a55-9d3b-0f7c1b7a1e01"), SPEED = UUID.fromString("6d3c5c2e-6a0f-4a55-9d3b-0f7c1b7a1e02");
    private static final int FIRST = 60, BREATH = 40, BAR = 4, AWAY = 60, VOTE = 600, PATIENCE = 2400, LOOTING = 2400, DEFEAT = 100, PUZZLE_LIMIT = 2400, WALK = 900, BOOST_LIMIT = 800, PUNISHERS = 6;
    /** On its monsters: those of a server that stopped meanwhile are taken away. */
    static final String FOE = "repalamod_dungeon";

    private static final float ANTIQUE_CHANCE = 0.25F;

    final Site site;
    /** Where the team is. */
    Hall hall;
    final int difficulty;
    final BossKind dungeon;
    final int total;
    final ServerLevel level;
    private final RandomSource random;
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Map<UUID, EnumMap<Boost, Integer>> boosts = new HashMap<>();
    private final Map<UUID, List<Boost>> offered = new HashMap<>();
    private final Map<UUID, Integer> votes = new HashMap<>();
    private final Set<UUID> mobs = new HashSet<>();
    private final Map<UUID, DungeonFoe> roles = new HashMap<>();
    /** Who already opened each chest. */
    private final Map<BlockPos, Set<UUID>> looted = new HashMap<>();
    /** How long each player has been out of the hall. */
    private final Map<UUID, Integer> away = new HashMap<>();
    private final List<RoomKind> rooms = new ArrayList<>();
    private List<RoomKind> choices = List.of();
    private Phase phase = Phase.ENTER;
    @Nullable
    private Puzzle puzzle;
    private int phaseTicks, clock, spent, par, lives, shards, waves, firstVote;
    private double score = 100;
    private boolean won, over;

    ExpeditionRun(ServerLevel level, Site site, int difficulty, Collection<ServerPlayer> team, long seed) {
        this.level = level;
        this.site = site;
        this.hall = site.first();
        this.dungeon = hall.kind();
        this.difficulty = difficulty;
        this.total = ROOMS[difficulty - 1];
        this.random = RandomSource.create(seed);
        this.lives = 2 + team.size();
        team.forEach(player -> members.add(player.getUUID()));
        site.mend(level);
        site.last().lock(level, true);
        for (Way way : site.ways()) Site.gate(level, way, false, true);
        announce(RoomKind.CLASSIC);
    }

    public static int rooms(int size) {
        return ROOMS[Math.max(1, Math.min(DIFFICULTIES, size)) - 1];
    }

    // --- The team ----------------------------------------------------------------------------------------------------

    boolean has(UUID player) {
        return members.contains(player);
    }

    boolean isOver() {
        return over;
    }

    Phase phase() {
        return phase;
    }

    RoomKind kind() {
        return rooms.get(rooms.size() - 1);
    }

    List<RoomKind> rooms() {
        return rooms;
    }

    List<RoomKind> choices() {
        return choices;
    }

    @Nullable
    Puzzle puzzle() {
        return puzzle;
    }

    int lives() {
        return lives;
    }

    int shards() {
        return shards;
    }

    double score() {
        double late = par == 0 ? 0 : Math.max(0, spent / 20.0D - par) / par;
        return Math.max(0, score - 40 * late);
    }

    Rank rank() {
        return Rank.of(score());
    }

    List<ServerPlayer> team() {
        return level.players().stream().filter(player -> has(player.getUUID())).toList();
    }

    int boost(Entity player, Boost boost) {
        EnumMap<Boost, Integer> own = boosts.get(player.getUUID());
        return own == null ? 0 : own.getOrDefault(boost, 0);
    }

    void give(ServerPlayer player, Boost boost) {
        boosts.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Boost.class)).merge(boost, 1, Integer::sum);
        if (boost == Boost.SECOND_CHANCE) lives++;
        modify(player, Attributes.MAX_HEALTH, HEALTH, 4.0D * boost(player, Boost.VITALITY), AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.MOVEMENT_SPEED, SPEED, 0.10D * boost(player, Boost.SPEED), AttributeModifier.Operation.MULTIPLY_BASE);
        if (boost == Boost.VITALITY) player.heal(4.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.4F, 1.6F);
    }

    private static void modify(LivingEntity entity, Attribute attribute, UUID id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, "Expedition", amount, operation));
    }

    /** The player is no longer part of it, wherever it goes. */
    void forget(ServerPlayer player) {
        members.remove(player.getUUID());
        votes.remove(player.getUUID());
        offered.remove(player.getUUID());
        modify(player, Attributes.MAX_HEALTH, HEALTH, 0, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.MOVEMENT_SPEED, SPEED, 0, AttributeModifier.Operation.ADDITION);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        ExpeditionNetwork.send(player, ExpeditionNetwork.State.NONE);
        if (members.isEmpty()) stop();
    }

    private void place(ServerPlayer player) {
        Vec3 up = hall.entrance();
        player.teleportTo(level, up.x, up.y, up.z, hall.turn(), 0.0F);
        player.resetFallDistance();
    }

    /** Nobody dies here: a life of the team is lost, and the expedition with the last one. */
    void fall(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        player.fallDistance = 0;
        if (phase == Phase.END) return;
        score -= 12;
        lives--;
        for (ServerPlayer member : team()) {
            member.sendSystemMessage(Component.translatable("message.repalamod.expedition.fall", player.getDisplayName(), Math.max(0, lives)).withStyle(ChatFormatting.RED));
        }
        if (lives < 0) {
            end(false);
            return;
        }
        place(player);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
        level.playSound(null, player.blockPosition(), ModSounds.DUNGEON_RESPAWN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // --- The rooms ---------------------------------------------------------------------------------------------------

    private void announce(RoomKind kind) {
        rooms.add(kind);
        if (kind == RoomKind.CLASSIC || kind == RoomKind.MINIBOSS) target().jars(level, random);
        phase = Phase.ENTER;
        phaseTicks = 0;
    }

    /** The hall of the present trial, which the team may still have to reach. */
    private Hall target() {
        return site.of(rooms.size() - 1, total);
    }

    void tick() {
        if (over) return;
        List<ServerPlayer> team = team();
        if (clock % 20 == 0) guard(team);
        if (over) return;
        phaseTicks++;
        if (phase == Phase.PLAY && kind() != RoomKind.BOOST) spent++;
        clock++;
        switch (phase) {
            case ENTER -> enter(team);
            case PLAY -> play(team);
            case CHOICE -> choose(team);
            case END -> {
                if (phaseTicks < (won ? LOOTING : DEFEAT) && !emptied(team)) break;
                for (ServerPlayer player : List.copyOf(team)) forget(player);
                return;
            }
        }
        if (clock % 40 == 0) for (ServerPlayer player : team) if (boost(player, Boost.REGENERATION) > 0) player.heal(boost(player, Boost.REGENERATION));
        if (clock % 10 == 0 && !over) sync(team);
    }

    /** The doors stay shut on both sides: whoever got out is no longer of the team, whoever got in is put out. */
    private void guard(List<ServerPlayer> team) {
        if (phase == Phase.END || rooms.size() == 1 && phase == Phase.ENTER) return;
        for (UUID id : List.copyOf(members)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null) continue;
            if (player.level() == level && site.holds(player.blockPosition())) away.remove(id);
            else if (away.merge(id, 20, Integer::sum) >= AWAY) forget(player);
        }
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (team.contains(player) || Expeditions.free(player) || !site.inside(player.position())) continue;
            Vec3 out = site.first().outside(level);
            player.teleportTo(level, out.x, out.y, out.z, 0.0F, 0.0F);
        }
    }

    /** The bars fall from the top while the team gathers; then a short rest between two trials. */
    private void enter(List<ServerPlayer> team) {
        if (target() != hall) {
            walk(team);
            return;
        }
        boolean first = rooms.size() == 1;
        if (first) {
            int fallen = phaseTicks - FIRST / 3;
            if (fallen == 0) for (ServerPlayer player : team) if (!hall.inside().contains(player.position())) place(player);
            if (fallen >= 0 && fallen % BAR == 0 && fallen / BAR < Hall.ROWS) hall.bars(level, Hall.ROWS - fallen / BAR, true);
        }
        if (phaseTicks < (first ? FIRST : BREATH)) return;
        if (first) for (ServerPlayer player : team) if (!hall.inside().contains(player.position())) place(player);
        phase = Phase.PLAY;
        phaseTicks = 0;
        par += Math.round(kind().par * (0.85F + 0.15F * difficulty));
        start(team);
    }

    /** The bars of the corridor rise, and fall again behind the last of the team. */
    private void walk(List<ServerPlayer> team) {
        Way way = site.ways().get(hall.index());
        if (phaseTicks == 1) Site.gate(level, way, false, false);
        boolean late = phaseTicks >= WALK;
        if (team.isEmpty() || !late && !team.stream().allMatch(player -> way.to().inside().contains(player.position()))) return;
        hall = site.halls().get(hall.index() + 1);
        Site.gate(level, way, true, true);
        for (ServerPlayer player : team) if (!hall.inside().contains(player.position())) place(player);
        phaseTicks = 0;
    }

    private void start(List<ServerPlayer> team) {
        mobs.clear();
        roles.clear();
        for (ServerPlayer player : team) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("expedition.repalamod." + kind().id() + ".goal").withStyle(ChatFormatting.GRAY)));
            player.connection.send(new ClientboundSetTitleTextPacket(name(kind()).withStyle(ChatFormatting.RED)));
        }
        switch (kind()) {
            case CLASSIC -> {
                waves = difficulty >= 3 ? 3 : 2;
                wave(team);
            }
            case MINIBOSS -> champion(team.size());
            case PUZZLE -> puzzle = Puzzle.draw(level, hall.board(), random, difficulty);
            case BOOST -> {
                offered.clear();
                for (ServerPlayer player : team) offerBoosts(player);
            }
            case MERCHANT -> {
                DungeonMerchantEntity merchant = ModEntities.DUNGEON_MERCHANT.get().create(level);
                if (merchant != null) {
                    merchant.moveTo(hall.stage().x, hall.stage().y, hall.stage().z, 0, 0);
                    merchant.addTag(FOE);
                    merchant.name(random.nextBoolean());
                    level.addFreshEntity(merchant);
                }
                clear(team);
            }
            case BOSS -> guardian(team.size());
        }
    }

    static MutableComponent name(RoomKind kind) {
        return Component.translatable("expedition.repalamod." + kind.id());
    }

    private void play(List<ServerPlayer> team) {
        switch (kind()) {
            case CLASSIC, MINIBOSS, BOSS -> {
                int left = countMobs();
                command(team);
                if (left > 0 || phaseTicks < 20) return;
                if (kind() == RoomKind.CLASSIC && --waves > 0) {
                    phaseTicks = 0;
                    wave(team);
                } else {
                    clear(team);
                }
            }
            case PUZZLE -> {
                puzzle.tick();
                // nobody is stuck: it gives way in the end, without a prize
                if (phaseTicks < PUZZLE_LIMIT) return;
                score -= 10;
                puzzle.clear();
                puzzle = null;
                clear(team);
            }
            case BOOST -> {
                if (phaseTicks >= BOOST_LIMIT) for (ServerPlayer player : team) if (offered.containsKey(player.getUUID())) pick(player, OfferKind.BOOSTS, 0);
                if (offered.keySet().stream().noneMatch(this::has)) clear(team);
            }
            case MERCHANT -> clear(team);
        }
    }

    private void clear(List<ServerPlayer> team) {
        shards += switch (kind()) {
            case CLASSIC -> 6;
            case MINIBOSS -> 14;
            case PUZZLE -> 10;
            default -> 0;
        } * (1 + (team.stream().anyMatch(player -> boost(player, Boost.GREED) > 0) ? 1 : 0));
        if (rooms.size() == total) {
            end(true);
            return;
        }
        if (kind() != RoomKind.MERCHANT && kind() != RoomKind.BOOST) for (ServerPlayer player : team) Jobs.work(player, dungeon.job(), 50.0D * difficulty);
        BlockPos hub = hall.hub();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, hub.getX() + 0.5D, hub.getY() + 1.5D, hub.getZ() + 0.5D, 30, 0.6D, 0.6D, 0.6D, 0.0D);
        sound(ModSounds.DUNGEON_SUCCESS.get(), 1.0F);
        phase = Phase.CHOICE;
        phaseTicks = 0;
        firstVote = -1;
        votes.clear();
        choices = drawRooms();
    }

    private List<RoomKind> drawRooms() {
        if (rooms.size() == total - 1) return List.of(RoomKind.BOSS);
        List<RoomKind> all = new ArrayList<>(List.of(RoomKind.CLASSIC, RoomKind.MINIBOSS, RoomKind.PUZZLE, RoomKind.BOOST, RoomKind.MERCHANT));
        RoomKind last = rooms.get(rooms.size() - 1);
        all.removeIf(kind -> kind != RoomKind.CLASSIC && kind == last);
        if (rooms.stream().filter(kind -> kind == RoomKind.MERCHANT).count() >= (total + 2) / 6 || shards < Goods.CARE.price) all.remove(RoomKind.MERCHANT);
        if (rooms.stream().filter(kind -> kind == RoomKind.BOOST).count() >= total / 3) all.remove(RoomKind.BOOST);
        List<RoomKind> drawn = new ArrayList<>();
        int count = 1 + random.nextInt(3);
        while (drawn.size() < count && !all.isEmpty()) drawn.add(all.remove(random.nextInt(all.size())));
        return drawn;
    }

    private void choose(List<ServerPlayer> team) {
        if (phaseTicks == 40) {
            if (choices.size() == 1) {
                next(choices.get(0));
                return;
            }
            if (kind() != RoomKind.MERCHANT) for (ServerPlayer player : team) offerRooms(player);
        }
        if (team.isEmpty()) return;
        boolean all = team.stream().allMatch(player -> votes.containsKey(player.getUUID()));
        if (!all && (firstVote < 0 || phaseTicks - firstVote < VOTE) && phaseTicks < PATIENCE) return;
        int[] counts = new int[choices.size()];
        votes.values().forEach(vote -> counts[vote]++);
        List<RoomKind> best = new ArrayList<>();
        int most = 0;
        for (int count : counts) most = Math.max(most, count);
        for (int i = 0; i < counts.length; i++) if (counts[i] == most) best.add(choices.get(i));
        next(best.get(random.nextInt(best.size())));
    }

    private void next(RoomKind kind) {
        for (Entity left : level.getEntitiesOfClass(DungeonMerchantEntity.class, hall.inside())) left.discard();
        announce(kind);
        for (ServerPlayer player : team()) player.displayClientMessage(Component.translatable("message.repalamod.expedition.open", name(kind)).withStyle(ChatFormatting.GOLD), true);
    }

    // --- The monsters ------------------------------------------------------------------------------------------------

    int countMobs() {
        mobs.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity mob) || !mob.isAlive());
        if (clock % 20 == 0) {
            for (UUID id : mobs) {
                Entity mob = level.getEntity(id);
                if (mob != null && !hall.inside().inflate(1).contains(mob.position())) mob.moveTo(hall.stage());
                if (mobs.size() <= 2 && phaseTicks > 600 && mob instanceof LivingEntity hidden) hidden.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60));
            }
        }
        return mobs.size();
    }

    private void wave(List<ServerPlayer> team) {
        List<DungeonFoe> foes = DungeonFoe.of(difficulty);
        int count = Math.min(16, 3 + difficulty + 2 * Math.max(1, team.size()));
        for (int i = 0; i < count; i++) spawn(foes.get(random.nextInt(foes.size())), 1.0D);
        sound(SoundEvents.RAID_HORN.value(), 1.0F);
    }

    /** One of a kind; in Nimbria and Manelios it comes with its twin. */
    private void champion(int players) {
        int twins = dungeon == BossKind.NIMBRIA || dungeon == BossKind.MANELIOS ? 2 : 1;
        for (int i = 0; i < twins; i++) {
            Mob champion = spawn(DungeonFoe.TANK, (2.2D + 0.4D * players) * (twins == 2 ? 0.65D : 1.0D));
            if (champion == null) continue;
            champion.setCustomName(Component.translatable("expedition.repalamod.champion." + dungeon.id()).withStyle(ChatFormatting.GOLD));
            champion.setCustomNameVisible(true);
            champion.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            champion.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
            champion.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
            champion.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        }
        for (int i = 0; i < 1 + difficulty; i++) spawn(i % 3 == 2 ? DungeonFoe.RANGED : DungeonFoe.MELEE, 0.6D);
        sound(SoundEvents.RAID_HORN.value(), 0.6F);
    }

    /** The two largest dungeons end with its dark form. */
    private void guardian(int players) {
        GuardianBossEntity boss = ModEntities.BOSSES.get(dungeon).get().create(level);
        if (boss == null) return;
        boss.moveTo(hall.stage().x, hall.stage().y, hall.stage().z, 0.0F, 0.0F);
        boss.addTag(FOE);
        boss.rise();
        boolean dark = difficulty >= 3;
        double health = boss.getMaxHealth() * (0.4D + 0.2D * difficulty) * (1.0D + 0.35D * (players - 1)) * (dark ? 1.15D : 1.0D) * hardness();
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        if (dark) {
            boss.darken();
            DungeonFoe.multiply(boss, Attributes.ATTACK_DAMAGE, 1.25D);
        }
        boss.setHealth((float) health);
        level.addFreshEntity(boss);
        mobs.add(boss.getUUID());
    }

    private static double hardness() {
        return Math.max(0.1D, Profiles.server().get(Rate.DUNGEON_DIFFICULTY));
    }

    @Nullable
    private Mob spawn(DungeonFoe foe, double strength) {
        return spawn(foe, strength, null);
    }

    /** Far from the players when there is room, unless a place is given. Its health and blows follow its colour and the size of the team. */
    @Nullable
    private Mob spawn(DungeonFoe foe, double strength, @Nullable Vec3 at) {
        Mob mob = foe.type(dungeon).create(level);
        if (mob == null) return null;
        List<ServerPlayer> team = team();
        int reach = hall.half() - 2;
        for (int i = 0; i < 40 && at == null; i++) {
            BlockPos place = hall.floor().offset(random.nextInt(2 * reach + 1) - reach, 1, random.nextInt(2 * reach + 1) - reach);
            mob.moveTo(place, random.nextFloat() * 360.0F, 0.0F);
            if (level.noCollision(mob) && team.stream().noneMatch(player -> player.distanceToSqr(mob) < 49)) at = mob.position();
        }
        if (at == null) at = hall.stage();
        mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
        // never a chicken nor a horse: they would not be counted
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE, mob instanceof Zombie ? new Zombie.ZombieGroupData(false, false) : null, null);
        if (mob instanceof Raider raider) raider.setCanJoinRaid(false);
        mob.setPersistenceRequired();
        mob.addTag(FOE);
        List.copyOf(mob.getPassengers()).forEach(Entity::discard);
        AttributeInstance help = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
        if (help != null) help.setBaseValue(0.0D);
        int shade = Math.max(0, difficulty - 1 - (random.nextInt(3) == 0 ? 1 : 0));
        foe.prepare(mob, dungeon, shade);
        DungeonFoe.multiply(mob, Attributes.MAX_HEALTH, foe.health * strength * (1.0D + DungeonFoe.STEP * shade) * (1.0D + 0.2D * Math.max(0, members.size() - 1)) * hardness());
        DungeonFoe.multiply(mob, Attributes.ATTACK_DAMAGE, foe.blow * (1.0D + 0.25D * shade) * hardness());
        mob.setHealth(mob.getMaxHealth());
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 1, mob.getZ(), 12, 0.3D, 0.6D, 0.3D, 0.02D);
        mobs.add(mob.getUUID());
        roles.put(mob.getUUID(), foe);
        List<ServerPlayer> near = new ArrayList<>(team);
        near.sort(Comparator.comparingDouble(mob::distanceToSqr));
        if (!near.isEmpty()) mob.setTarget(near.get(0));
        return mob;
    }

    /** The mages and those who fly do not fight by themselves. */
    private void command(List<ServerPlayer> team) {
        if (phaseTicks % 50 != 0) return;
        List<Mob> foes = new ArrayList<>();
        for (UUID id : mobs) if (level.getEntity(id) instanceof Mob mob && mob.isAlive()) foes.add(mob);
        for (Mob mob : foes) {
            DungeonFoe role = roles.get(mob.getUUID());
            if (role == DungeonFoe.MAGE && phaseTicks % 100 == 0) DungeonFoe.cast(level, mob, foes, team);
            if (role == DungeonFoe.FLYING) DungeonFoe.shoot(level, mob, 0.8D + 0.4D * difficulty);
        }
    }

    void enlist(Entity foe) {
        mobs.add(foe.getUUID());
    }

    int looted() {
        return looted.values().stream().mapToInt(Set::size).sum();
    }

    boolean isFoe(Entity entity) {
        return mobs.contains(entity.getUUID());
    }

    /** The fighters of Manelios split when they die, once. */
    void killed(Entity foe) {
        if (kind() != RoomKind.PUZZLE) shards++;
        if (dungeon != BossKind.MANELIOS || roles.get(foe.getUUID()) != DungeonFoe.MELEE || foe instanceof Zombie small && small.isBaby()) return;
        for (int i = -1; i <= 1; i += 2) if (spawn(DungeonFoe.MELEE, 0.35D, foe.position().add(0.4D * i, 0.0D, 0.0D)) instanceof Zombie half) half.setBaby(true);
    }

    /** A jar broken by a player: shards, care, or only pieces. */
    void jar(ServerPlayer player, BlockPos pos) {
        level.destroyBlock(pos, false);
        Milestones.reach(player, "dungeon_jar");
        float roll = random.nextFloat();
        if (roll < 0.4F) shards += 1 + random.nextInt(2);
        else if (roll < 0.55F) player.heal(4.0F);
        else if (roll < 0.62F) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
        else return;
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 8, 0.3D, 0.3D, 0.3D, 0.0D);
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5F, 1.4F);
    }

    /** Everyone has their own prizes in each chest, once, and needs a bag to carry them. */
    private void open(ServerPlayer player, BlockPos chest) {
        if (!won) {
            player.displayClientMessage(Component.translatable("message.repalamod.expedition.chained").withStyle(ChatFormatting.RED), true);
            return;
        }
        Set<UUID> done = looted.computeIfAbsent(chest, pos -> new HashSet<>());
        if (done.contains(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.repalamod.expedition.looted").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!DungeonGear.hasBag(player)) {
            player.displayClientMessage(Component.translatable("message.repalamod.expedition.bag").withStyle(ChatFormatting.RED), true);
            player.playNotifySound(ModSounds.DUNGEON_ERROR.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            return;
        }
        done.add(player.getUUID());
        List<Card> cards = draw(player, PRIZES[difficulty - 1], difficulty * 2 - 2);
        // and some of what the place itself has kept
        List<ItemStack> kept = new ArrayList<>(level.getServer().getLootData().getLootTable(DungeonStructure.chest(dungeon)).getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, chest.getCenter()).create(LootContextParamSets.CHEST)));
        for (int i = 0; i < 2 && !kept.isEmpty(); i++) cards.add(new Card(Rarity.COMMON, kept.remove(random.nextInt(kept.size()))));
        for (Card card : cards) DungeonGear.give(player, card.stack().copy());
        level.blockEvent(chest, level.getBlockState(chest).getBlock(), 1, 1);
        level.playSound(null, chest, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 0.8F);
        ExpeditionNetwork.send(player, new ExpeditionNetwork.Result(true, true, 0, 0, 0, cards));
    }

    private boolean emptied(List<ServerPlayer> team) {
        return won && looted.size() == site.last().chests().size() && looted.values().stream().allMatch(done -> team.stream().allMatch(player -> done.contains(player.getUUID())));
    }

    // --- The cards ---------------------------------------------------------------------------------------------------

    private void offerRooms(ServerPlayer player) {
        ExpeditionNetwork.send(player, new ExpeditionNetwork.Offer(OfferKind.ROOMS, choices.stream().mapToInt(Enum::ordinal).toArray(), new int[0], shards));
    }

    private void offerBoosts(ServerPlayer player) {
        List<Boost> three = offered.computeIfAbsent(player.getUUID(), id -> Boost.draw(random, 3, difficulty * 2));
        ExpeditionNetwork.send(player, new ExpeditionNetwork.Offer(OfferKind.BOOSTS, three.stream().mapToInt(Enum::ordinal).toArray(), new int[0], shards));
    }

    private void offerGoods(ServerPlayer player) {
        int[] goods = new int[Goods.values().length], prices = new int[goods.length];
        for (Goods each : Goods.values()) {
            goods[each.ordinal()] = each.ordinal();
            prices[each.ordinal()] = each.price;
        }
        ExpeditionNetwork.send(player, new ExpeditionNetwork.Offer(OfferKind.SHOP, goods, prices, shards));
    }

    /** From the client: nothing of it is trusted. */
    void pick(ServerPlayer player, OfferKind kind, int index) {
        if (index < 0 || over) return;
        switch (kind) {
            case ROOMS -> {
                if (phase != Phase.CHOICE || index >= choices.size()) return;
                if (firstVote < 0) firstVote = phaseTicks;
                votes.put(player.getUUID(), index);
                for (ServerPlayer member : team()) {
                    if (member != player) member.displayClientMessage(Component.translatable("message.repalamod.expedition.vote", player.getDisplayName(), name(choices.get(index))), false);
                }
            }
            case BOOSTS -> {
                List<Boost> three = offered.get(player.getUUID());
                if (three == null || index >= three.size()) return;
                offered.remove(player.getUUID());
                give(player, three.get(index));
            }
            case SHOP -> {
                if (!shopOpen() || index >= Goods.values().length) return;
                Goods goods = Goods.values()[index];
                if (shards < goods.price) return;
                shards -= goods.price;
                switch (goods) {
                    case CARE -> {
                        for (ServerPlayer member : team()) {
                            member.setHealth(member.getMaxHealth());
                            member.getFoodData().eat(20, 1.0F);
                        }
                    }
                    case BOOST -> {
                        Boost boost = Boost.draw(random, 1, 2 + difficulty * 2).get(0);
                        give(player, boost);
                        player.displayClientMessage(Component.translatable("message.repalamod.expedition.boost", Component.translatable("boost.repalamod." + boost.id())).withStyle(ChatFormatting.GOLD), true);
                    }
                    case LIFE -> lives++;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
                offerGoods(player);
            }
        }
    }

    /** A click on a block. True when it was for the expedition. */
    boolean click(ServerPlayer player, BlockPos pos) {
        if (site.last().chests().containsKey(pos)) {
            open(player, pos);
            return true;
        }
        if (pos.equals(hall.hub())) {
            if (phase == Phase.CHOICE && choices.size() > 1) offerRooms(player);
            else if (phase == Phase.PLAY && offered.containsKey(player.getUUID())) offerBoosts(player);
            return true;
        }
        if (phase != Phase.PLAY || puzzle == null) return false;
        switch (puzzle.click(pos)) {
            case NOTHING -> {
                return false;
            }
            case GOOD -> {}
            case WRONG -> {
                score -= 3;
                // a punishment, not a farm
                for (int i = 0; i < 2 && countMobs() < PUNISHERS; i++) spawn(DungeonFoe.MELEE, 0.6D);
            }
            case SOLVED -> {
                puzzle.clear();
                puzzle = null;
                for (UUID id : mobs) if (level.getEntity(id) instanceof Mob mob) mob.discard();
                clear(team());
            }
        }
        return true;
    }

    private boolean shopOpen() {
        return kind() == RoomKind.MERCHANT;
    }

    boolean talk(ServerPlayer player, Entity entity) {
        if (!(entity instanceof DungeonMerchantEntity merchant) || !shopOpen()) return false;
        merchant.greet();
        offerGoods(player);
        return true;
    }

    // --- The end -----------------------------------------------------------------------------------------------------

    void end(boolean victory) {
        won = victory;
        phase = Phase.END;
        phaseTicks = 0;
        Rank rank = rank();
        int seconds = spent / 20;
        for (ServerPlayer player : team()) {
            List<Card> cards = victory && DungeonGear.hasBag(player) ? cards(player, rank) : List.of();
            if (victory) {
                if (cards.isEmpty()) player.displayClientMessage(Component.translatable("message.repalamod.expedition.bag").withStyle(ChatFormatting.RED), false);
                Expeditions.record(player, dungeon, difficulty, rank);
                Jobs.work(player, dungeon.job(), 400.0D * difficulty);
                Milestones.reach(player, "dungeon_" + dungeon.id());
                if (difficulty >= 3) Milestones.reach(player, "dungeon_dark");
                if (BossKind.GUARDIANS.stream().allMatch(kind -> Expeditions.best(player, kind, DIFFICULTIES) >= 0)) Milestones.reach(player, "dungeon_all");
                SeasonPass.earn(player, 15 * difficulty);
                Milestones.reach(player, "expedition");
                if (rank == Rank.S_PLUS) Milestones.reach(player, "expedition_perfect");
                if (difficulty == DIFFICULTIES) Milestones.reach(player, "expedition_last");
            }
            for (Card card : cards) DungeonGear.give(player, card.stack().copy());
            ExpeditionNetwork.send(player, new ExpeditionNetwork.Result(false, victory, rank.ordinal(), seconds, (int) score(), cards));
        }
        sound(victory ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.WITHER_SPAWN, victory ? 1.0F : 0.6F);
        for (UUID id : mobs) if (level.getEntity(id) instanceof Mob mob) mob.discard();
        site.openAll(level);
        if (victory) {
            site.last().lock(level, false);
            for (BlockPos chest : site.last().chests().keySet()) {
                level.sendParticles(ParticleTypes.END_ROD, chest.getX() + 0.5D, chest.getY() + 1.0D, chest.getZ() + 0.5D, 25, 0.4D, 0.4D, 0.4D, 0.03D);
                level.playSound(null, chest, ModSounds.LOOT_SPAWN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        } else {
            Vec3 out = site.first().outside(level);
            for (ServerPlayer player : team()) player.teleportTo(level, out.x, out.y, out.z, 0.0F, 0.0F);
        }
    }

    private List<Card> cards(ServerPlayer player, Rank rank) {
        List<Card> cards = new ArrayList<>(draw(player, 1 + rank.ordinal(), difficulty * 2 - 2 + (rank.ordinal() >= Rank.S.ordinal() ? 2 : 0)));
        // the antique armour is only at the end of the gigantic dungeons, one piece for each guardian
        Item antique = difficulty < DIFFICULTIES || random.nextFloat() >= ANTIQUE_CHANCE ? null : AntiqueArmorItem.keptBy(dungeon);
        if (antique != null) cards.add(new Card(Rarity.LEGENDARY, new ItemStack(antique)));
        return cards;
    }

    /** From the tables of the dungeon; the richest entries ask for a larger one. */
    private List<Card> draw(ServerPlayer player, int count, int luck) {
        List<Card> cards = new ArrayList<>();
        count = (int) Math.round(count * Profiles.server().get(Rate.DUNGEON_LOOT));
        for (int i = 0; i < Math.min(count, 20); i++) {
            Rarity rarity = Rarity.draw(random, luck);
            for (ItemStack stack : level.getServer().getLootData().getLootTable(table(dungeon, rarity)).getRandomItems(new LootParams.Builder(level).withLuck(difficulty - 1).create(LootContextParamSets.EMPTY))) cards.add(new Card(rarity, stack));
        }
        return cards;
    }

    static ResourceLocation table(BossKind dungeon, Rarity rarity) {
        return RepalamodMod.id("dungeon/" + dungeon.id() + "/" + rarity.id());
    }

    /** The hall waits for the next team. */
    private void stop() {
        if (over) return;
        over = true;
        if (puzzle != null) puzzle.clear();
        Expeditions.release(level, site);
    }

    private void sync(List<ServerPlayer> team) {
        String goal = switch (phase) {
            case ENTER -> target() == hall ? "ready" : "walk";
            case PLAY -> kind() == RoomKind.PUZZLE && puzzle != null ? puzzle.id() : kind().id();
            case CHOICE -> kind() == RoomKind.MERCHANT && phaseTicks < 200 ? "merchant" : "choice";
            case END -> won ? "won" : "lost";
        };
        int count = phase == Phase.PLAY ? mobs.size() : phase == Phase.END ? ((won ? LOOTING : DEFEAT) - phaseTicks) / 20 : phase == Phase.ENTER ? target() != hall ? (WALK - phaseTicks) / 20 : ((rooms.size() == 1 ? FIRST : BREATH) - phaseTicks + 19) / 20 : 0;
        ExpeditionNetwork.State state = new ExpeditionNetwork.State(rooms.stream().mapToInt(Enum::ordinal).toArray(), total, lives, shards, spent / 20, (int) score(), phase == Phase.PLAY, goal, count, BossKind.GUARDIANS.indexOf(dungeon), difficulty);
        for (ServerPlayer player : team) ExpeditionNetwork.send(player, state);
    }

    private void sound(SoundEvent sound, float pitch) {
        level.playSound(null, hall.stage().x, hall.stage().y + 1, hall.stage().z, sound, SoundSource.HOSTILE, 1.5F, pitch);
    }
}
