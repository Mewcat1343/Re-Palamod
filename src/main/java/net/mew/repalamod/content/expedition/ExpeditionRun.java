package net.mew.repalamod.content.expedition;

import net.minecraft.world.item.Item;
import net.mew.repalamod.content.armor.AntiqueArmorItem;
import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Card;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.OfferKind;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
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

/** One team in its rooms, from the first wave to the guardian. The rooms are built one after the other, as the team chooses them. */
public final class ExpeditionRun {
    /** The sizes, from small to gigantic, and the one of a world without them. */
    public static final int DIFFICULTIES = 4, PLAIN = 2;
    private static final int[] ROOMS = {4, 6, 8, 12};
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
    private static final int STRAGGLERS = 160, VOTE = 600, PATIENCE = 2400, END = 300, PUZZLE_LIMIT = 2400, BOOST_LIMIT = 800, PUNISHERS = 6, LOOTING = 240;

    private static final float ANTIQUE_CHANCE = 0.25F;

    final int slot, difficulty;
    final BossKind dungeon;
    final int total;
    final RoomTheme theme;
    private final ServerLevel level;
    private final RandomSource random;
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Map<UUID, EnumMap<Boost, Integer>> boosts = new HashMap<>();
    private final Map<UUID, List<Boost>> offered = new HashMap<>();
    private final Map<UUID, Integer> votes = new HashMap<>();
    private final Set<UUID> mobs = new HashSet<>();
    private final Map<UUID, DungeonFoe> roles = new HashMap<>();
    /** Who already opened the chest of the room. */
    private final Set<UUID> looted = new HashSet<>();
    @Nullable
    private BlockPos chest;
    private int prizes;
    private final List<RoomKind> rooms = new ArrayList<>();
    private List<RoomKind> choices = List.of();
    private Room room;
    private Phase phase = Phase.ENTER;
    @Nullable
    private Puzzle puzzle;
    private int phaseTicks, clock, spent, par, lives, shards, waves, firstVote;
    private double score = 100;
    private boolean won, over;

    ExpeditionRun(ServerLevel level, int slot, BossKind dungeon, int difficulty, Collection<ServerPlayer> team, long seed) {
        this.level = level;
        this.slot = slot;
        this.dungeon = dungeon;
        this.difficulty = difficulty;
        this.total = ROOMS[difficulty - 1];
        this.random = RandomSource.create(seed);
        this.theme = RoomTheme.of(dungeon);
        this.lives = 2 + team.size();
        team.forEach(player -> members.add(player.getUUID()));
        build(RoomKind.CLASSIC);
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

    Room room() {
        return room;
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
        Vec3 up = room.entrance();
        player.teleportTo(level, up.x, up.y, up.z, -90.0F, 0.0F);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
        level.playSound(null, player.blockPosition(), ModSounds.DUNGEON_RESPAWN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // --- The rooms ---------------------------------------------------------------------------------------------------

    private void build(RoomKind kind) {
        rooms.add(kind);
        room = Room.at(level, slot, rooms.size() - 1, theme, kind);
        room.build(random, rooms.size() == 1, rooms.size() == total);
        if (kind == RoomKind.CLASSIC || kind == RoomKind.MINIBOSS) room.jars(random);
        phase = Phase.ENTER;
        phaseTicks = 0;
    }

    void tick() {
        if (over) return;
        List<ServerPlayer> team = team();
        phaseTicks++;
        if (phase == Phase.PLAY && room.kind() != RoomKind.BOOST) spent++;
        clock++;
        switch (phase) {
            case ENTER -> enter(team);
            case PLAY -> play(team);
            case CHOICE -> choose(team);
            case END -> {
                if (phaseTicks < END || team.isEmpty()) return;
                gather(team);
                for (ServerPlayer player : team) Expeditions.sendHome(player);
            }
        }
        if (clock % 40 == 0) for (ServerPlayer player : team) if (boost(player, Boost.REGENERATION) > 0) player.heal(boost(player, Boost.REGENERATION));
        if (clock % 10 == 0 && !over) sync(team);
    }

    private void enter(List<ServerPlayer> team) {
        boolean first = rooms.size() == 1;
        long inside = team.stream().filter(player -> room.inside().contains(player.position())).count();
        if (inside == 0 && !first) {
            phaseTicks = 0;
            return;
        }
        if (first ? phaseTicks < 60 : inside < team.size() && phaseTicks < STRAGGLERS || phaseTicks < 15) return;
        for (ServerPlayer player : team) {
            if (!room.inside().contains(player.position())) player.teleportTo(level, room.entrance().x, room.entrance().y, room.entrance().z, -90.0F, 0.0F);
        }
        if (!first) room.closeBehind();
        phase = Phase.PLAY;
        phaseTicks = 0;
        par += Math.round(room.kind().par * (0.85F + 0.15F * difficulty));
        start(team);
    }

    private void start(List<ServerPlayer> team) {
        mobs.clear();
        roles.clear();
        for (ServerPlayer player : team) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("expedition.repalamod." + room.kind().id() + ".goal").withStyle(ChatFormatting.GRAY)));
            player.connection.send(new ClientboundSetTitleTextPacket(name(room.kind()).withStyle(ChatFormatting.RED)));
        }
        sound(SoundEvents.IRON_DOOR_CLOSE, 0.7F);
        switch (room.kind()) {
            case CLASSIC -> {
                waves = difficulty >= 3 ? 3 : 2;
                wave(team);
            }
            case MINIBOSS -> champion(team.size());
            case PUZZLE -> puzzle = Puzzle.draw(level, room.floor(), random, difficulty);
            case BOOST -> {
                offered.clear();
                for (ServerPlayer player : team) offerBoosts(player);
            }
            case MERCHANT -> {
                DungeonMerchantEntity merchant = ModEntities.DUNGEON_MERCHANT.get().create(level);
                if (merchant != null) {
                    merchant.moveTo(room.middle().x, room.middle().y, room.middle().z - 4, 0, 0);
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
        switch (room.kind()) {
            case CLASSIC, MINIBOSS, BOSS -> {
                int left = countMobs();
                command(team);
                if (left > 0 || phaseTicks < 20) return;
                if (room.kind() == RoomKind.CLASSIC && --waves > 0) {
                    phaseTicks = 0;
                    wave(team);
                } else {
                    clear(team);
                }
            }
            case PUZZLE -> {
                puzzle.tick();
                // nobody stays locked in: the door gives way in the end, without a prize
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
        shards += switch (room.kind()) {
            case CLASSIC -> 6;
            case MINIBOSS -> 14;
            case PUZZLE -> 10;
            default -> 0;
        } * (1 + (team.stream().anyMatch(player -> boost(player, Boost.GREED) > 0) ? 1 : 0));
        if (rooms.size() == total) {
            end(true);
            return;
        }
        level.setBlock(room.floor().above(), Blocks.LODESTONE.defaultBlockState(), 18);
        looted.clear();
        chest = switch (room.kind()) {
            case CLASSIC, MINIBOSS, PUZZLE -> room.floor().offset(0, 1, -4);
            default -> null;
        };
        if (chest != null) {
            prizes = 1 + (difficulty + 1) / 2 + (room.kind() == RoomKind.MINIBOSS ? 1 : 0);
            level.setBlock(chest, chest().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), 18);
            level.sendParticles(ParticleTypes.END_ROD, chest.getX() + 0.5D, chest.getY() + 1.0D, chest.getZ() + 0.5D, 25, 0.4D, 0.4D, 0.4D, 0.03D);
            level.playSound(null, chest, ModSounds.LOOT_SPAWN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            for (ServerPlayer player : team) Jobs.work(player, dungeon.job(), 50.0D * difficulty);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, room.middle().x, room.middle().y + 1, room.middle().z, 30, 0.6D, 0.6D, 0.6D, 0.0D);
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
            if (room.kind() != RoomKind.MERCHANT && chest == null) for (ServerPlayer player : team) offerRooms(player);
        }
        // the chest first; the lodestone is there for those in a hurry
        if (phaseTicks == LOOTING && chest != null) for (ServerPlayer player : team) if (!votes.containsKey(player.getUUID())) offerRooms(player);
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
        Room before = room;
        build(kind);
        before.openFront();
        level.playSound(null, before.floor().offset(Room.HALF, 2, 0), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0F, 0.6F);
        for (ServerPlayer player : team()) player.displayClientMessage(Component.translatable("message.repalamod.expedition.open", name(kind)).withStyle(ChatFormatting.GOLD), true);
    }

    // --- The monsters ------------------------------------------------------------------------------------------------

    int countMobs() {
        mobs.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity mob) || !mob.isAlive());
        if (clock % 20 == 0) {
            for (UUID id : mobs) {
                Entity mob = level.getEntity(id);
                if (mob != null && !room.inside().inflate(1).contains(mob.position())) mob.moveTo(room.middle());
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
        boss.moveTo(room.middle().x, room.middle().y, room.middle().z, 90.0F, 0.0F);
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
        for (int i = 0; i < 30 && at == null; i++) {
            BlockPos place = room.floor().offset(random.nextInt(2 * Room.HALF - 1) - Room.HALF + 1, 1, random.nextInt(2 * Room.HALF - 1) - Room.HALF + 1);
            mob.moveTo(place, random.nextFloat() * 360.0F, 0.0F);
            if (level.noCollision(mob) && team.stream().noneMatch(player -> player.distanceToSqr(mob) < 49)) break;
        }
        if (at != null) mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
        // never a chicken nor a horse: they would not be counted
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE, mob instanceof Zombie ? new Zombie.ZombieGroupData(false, false) : null, null);
        if (mob instanceof Raider raider) raider.setCanJoinRaid(false);
        mob.setPersistenceRequired();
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

    boolean isFoe(Entity entity) {
        return mobs.contains(entity.getUUID());
    }

    /** The fighters of Manelios split when they die, once. */
    void killed(Entity foe) {
        if (room.kind() != RoomKind.PUZZLE) shards++;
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

    /** The metal of the chests grows with the dungeon. */
    private Block chest() {
        return switch (difficulty) {
            case 1 -> ModBlocks.AMETHYST_CHEST.get();
            case 2 -> ModBlocks.TITANE_CHEST.get();
            case 3 -> ModBlocks.PALADIUM_CHEST.get();
            default -> ModBlocks.ENDIUM_CHEST.get();
        };
    }

    @Nullable
    BlockPos chestPlace() {
        return chest;
    }

    /** Everyone has their own prizes in it, once, and needs a bag to carry them. */
    private void open(ServerPlayer player) {
        if (looted.contains(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.repalamod.expedition.looted").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!DungeonGear.hasBag(player)) {
            player.displayClientMessage(Component.translatable("message.repalamod.expedition.bag").withStyle(ChatFormatting.RED), true);
            player.playNotifySound(ModSounds.DUNGEON_ERROR.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            return;
        }
        looted.add(player.getUUID());
        List<Card> cards = draw(player, prizes, difficulty * 2 - 2);
        for (Card card : cards) Expeditions.keep(player, card.stack().copy());
        level.blockEvent(chest, level.getBlockState(chest).getBlock(), 1, 1);
        ExpeditionNetwork.send(player, new ExpeditionNetwork.Result(true, true, 0, 0, 0, cards));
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
        if (pos.equals(chest)) {
            open(player);
            return true;
        }
        if (phase == Phase.CHOICE && level.getBlockState(pos).is(Blocks.LODESTONE)) {
            if (choices.size() > 1) offerRooms(player);
            return true;
        }
        if (phase == Phase.PLAY && offered.containsKey(player.getUUID())) {
            offerBoosts(player);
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

    /** The merchant still sells while the team walks to the next room. */
    private boolean shopOpen() {
        return room.kind() == RoomKind.MERCHANT || phase == Phase.ENTER && rooms.size() > 1 && rooms.get(rooms.size() - 2) == RoomKind.MERCHANT;
    }

    boolean talk(ServerPlayer player, Entity entity) {
        if (!(entity instanceof DungeonMerchantEntity merchant) || !shopOpen()) return false;
        merchant.greet();
        offerGoods(player);
        return true;
    }

    // --- The end -----------------------------------------------------------------------------------------------------

    private void end(boolean victory) {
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
            for (Card card : cards) Expeditions.keep(player, card.stack().copy());
            ExpeditionNetwork.send(player, new ExpeditionNetwork.Result(false, victory, rank.ordinal(), seconds, (int) score(), cards));
        }
        sound(victory ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.WITHER_SPAWN, victory ? 1.0F : 0.6F);
        for (UUID id : mobs) if (level.getEntity(id) instanceof Mob mob) mob.discard();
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

    /** Monsters leave nothing here: whatever lies on the ground was thrown by a player, who gets it back. */
    private void gather(List<ServerPlayer> team) {
        for (int i = 0; i < rooms.size(); i++) {
            for (ItemEntity left : level.getEntitiesOfClass(ItemEntity.class, Room.at(level, slot, i, theme, rooms.get(i)).inside().inflate(4))) {
                ServerPlayer owner = team.stream().filter(player -> player == left.getOwner()).findFirst().orElse(team.get(0));
                Expeditions.keep(owner, left.getItem().copy());
                left.discard();
            }
        }
    }

    /** Empties the last room; the next expedition builds over the walls. */
    private void stop() {
        over = true;
        for (int i = 0; i < rooms.size(); i++) {
            Room each = Room.at(level, slot, i, theme, rooms.get(i));
            for (Entity left : level.getEntities((Entity) null, each.inside().inflate(4), entity -> !(entity instanceof ServerPlayer))) left.discard();
        }
    }

    private void sync(List<ServerPlayer> team) {
        String goal = switch (phase) {
            case ENTER -> rooms.size() == 1 ? "ready" : "advance";
            case PLAY -> room.kind() == RoomKind.PUZZLE && puzzle != null ? puzzle.id() : room.kind().id();
            case CHOICE -> room.kind() == RoomKind.MERCHANT && phaseTicks < 200 ? "merchant" : "choice";
            case END -> won ? "won" : "lost";
        };
        int count = phase == Phase.PLAY ? mobs.size() : phase == Phase.END ? (END - phaseTicks) / 20 : phase == Phase.ENTER && rooms.size() == 1 ? 3 - phaseTicks / 20 : 0;
        ExpeditionNetwork.State state = new ExpeditionNetwork.State(rooms.stream().mapToInt(Enum::ordinal).toArray(), total, lives, shards, spent / 20, (int) score(), phase == Phase.PLAY, goal, count, BossKind.GUARDIANS.indexOf(dungeon), difficulty);
        for (ServerPlayer player : team) ExpeditionNetwork.send(player, state);
    }

    private void sound(SoundEvent sound, float pitch) {
        level.playSound(null, room.middle().x, room.middle().y + 1, room.middle().z, sound, SoundSource.HOSTILE, 1.5F, pitch);
    }
}
