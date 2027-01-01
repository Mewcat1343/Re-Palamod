package net.mew.repalamod.registry;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alchemy.GlueballEntity;
import net.mew.repalamod.content.corruption.CorruptedSkeleton;
import net.mew.repalamod.content.corruption.CorruptedSlime;
import net.mew.repalamod.content.corruption.CorruptedZombie;
import net.mew.repalamod.content.gadget.VolleyBallEntity;
import net.mew.repalamod.content.arrow.ModArrowEntity;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.BossPropEntity;
import net.mew.repalamod.content.expedition.DungeonMerchantEntity;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.explosive.DynamiteEntity;
import net.mew.repalamod.content.explosive.ModTntEntity;
import net.mew.repalamod.content.finder.HomeGuardEntity;
import net.mew.repalamod.content.golem.GolemEntity;
import net.mew.repalamod.content.grapple.GrappleEntity;
import net.mew.repalamod.content.mount.ElephantEntity;
import net.mew.repalamod.content.mount.MountEntity;
import net.mew.repalamod.content.mount.MountKind;
import net.mew.repalamod.content.pet.PetEntity;
import net.mew.repalamod.content.wood.ModBoatEntity;
import net.mew.repalamod.content.wood.ModChestBoatEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RepalamodMod.MODID);

    public static final RegistryObject<EntityType<DynamiteEntity>> DYNAMITE = ENTITIES.register("dynamite_projectile",
            () -> EntityType.Builder.<DynamiteEntity>of(DynamiteEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("dynamite_projectile"));

    public static final RegistryObject<EntityType<GlueballEntity>> GLUEBALL = ENTITIES.register("glueball",
            () -> EntityType.Builder.<GlueballEntity>of(GlueballEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("glueball"));

    public static final RegistryObject<EntityType<net.mew.repalamod.content.cave.GeodeEntity>> GEODE = ENTITIES.register("geode",
            () -> EntityType.Builder.<net.mew.repalamod.content.cave.GeodeEntity>of(net.mew.repalamod.content.cave.GeodeEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(4).updateInterval(10).build("geode"));

    public static final RegistryObject<EntityType<ModTntEntity>> TNT = ENTITIES.register("tnt",
            () -> EntityType.Builder.<ModTntEntity>of(ModTntEntity::new, MobCategory.MISC).fireImmune().sized(0.98F, 0.98F)
                    .clientTrackingRange(10).updateInterval(10).build("tnt"));

    public static final RegistryObject<EntityType<ModArrowEntity>> ARROW = ENTITIES.register("arrow",
            () -> EntityType.Builder.<ModArrowEntity>of(ModArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).updateInterval(20).build("arrow"));


    public static final RegistryObject<EntityType<GrappleEntity>> GRAPPLE = ENTITIES.register("grapple",
            () -> EntityType.Builder.<GrappleEntity>of(GrappleEntity::new, MobCategory.MISC).sized(0.2F, 0.2F).noSave().noSummon().clientTrackingRange(6).updateInterval(2).build("grapple"));

    public static final RegistryObject<EntityType<VolleyBallEntity>> VOLLEY_BALL = ENTITIES.register("volley_ball",
            () -> EntityType.Builder.<VolleyBallEntity>of(VolleyBallEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(2).build("volley_ball"));

    public static final RegistryObject<EntityType<ModBoatEntity>> BOAT = ENTITIES.register("boat",
            () -> EntityType.Builder.<ModBoatEntity>of(ModBoatEntity::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build("boat"));

    public static final RegistryObject<EntityType<ModChestBoatEntity>> CHEST_BOAT = ENTITIES.register("chest_boat",
            () -> EntityType.Builder.<ModChestBoatEntity>of(ModChestBoatEntity::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build("chest_boat"));

    public static final RegistryObject<EntityType<PetEntity>> SNAIL = ENTITIES.register("snail",
            () -> EntityType.Builder.<PetEntity>of(PetEntity::new, MobCategory.CREATURE).sized(0.7F, 0.7F).clientTrackingRange(8).build("snail"));

    public static final RegistryObject<EntityType<PetEntity>> CRAB = ENTITIES.register("crab",
            () -> EntityType.Builder.<PetEntity>of(PetEntity::new, MobCategory.CREATURE).sized(0.8F, 0.5F).clientTrackingRange(8).build("crab"));

    public static final RegistryObject<EntityType<CorruptedZombie>> CORRUPTED_ZOMBIE = ENTITIES.register("corrupted_zombie",
            () -> EntityType.Builder.<CorruptedZombie>of(CorruptedZombie::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("corrupted_zombie"));
    public static final RegistryObject<EntityType<CorruptedSkeleton>> CORRUPTED_SKELETON = ENTITIES.register("corrupted_skeleton",
            () -> EntityType.Builder.<CorruptedSkeleton>of(CorruptedSkeleton::new, MobCategory.MONSTER).sized(0.6F, 1.99F).clientTrackingRange(8).build("corrupted_skeleton"));
    public static final RegistryObject<EntityType<CorruptedSlime>> CORRUPTED_SLIME = ENTITIES.register("corrupted_slime",
            () -> EntityType.Builder.<CorruptedSlime>of(CorruptedSlime::new, MobCategory.MONSTER).sized(2.04F, 2.04F).clientTrackingRange(10).build("corrupted_slime"));

    /** The three mounts, and the elephant whose tusks make their horns. */
    public static final Map<MountKind, RegistryObject<EntityType<MountEntity>>> MOUNTS = new EnumMap<>(MountKind.class);
    public static final RegistryObject<EntityType<ElephantEntity>> ELEPHANT = ENTITIES.register("elephant",
            () -> EntityType.Builder.<ElephantEntity>of(ElephantEntity::new, MobCategory.CREATURE).sized(2.2F, 3.2F).clientTrackingRange(10).build("elephant"));
    public static final RegistryObject<EntityType<GolemEntity>> GUARDIAN_GOLEM = ENTITIES.register("guardian_golem",
            () -> EntityType.Builder.<GolemEntity>of(GolemEntity::new, MobCategory.MISC).sized(1.5F, 2.75F).clientTrackingRange(10).build("guardian_golem"));
    public static final Map<BossKind, RegistryObject<EntityType<GuardianBossEntity>>> BOSSES = new EnumMap<>(BossKind.class);

    static {
        for (MountKind kind : MountKind.values()) {
            float width = kind == MountKind.RAVIROK ? 1.85F : kind == MountKind.TEDAROK ? 1.4F : 2.2F;
            MOUNTS.put(kind, ENTITIES.register(kind.id(), () -> EntityType.Builder.<MountEntity>of((type, level) -> new MountEntity(type, level, kind), MobCategory.CREATURE)
                    .sized(width, kind == MountKind.DANCAROK ? 1.9F : 1.6F).clientTrackingRange(10).updateInterval(2).build(kind.id())));
        }
        for (BossKind kind : BossKind.values()) {
            BOSSES.put(kind, ENTITIES.register(kind.id(), () -> {
                EntityType.Builder<GuardianBossEntity> builder = EntityType.Builder.<GuardianBossEntity>of((type, level) -> new GuardianBossEntity(type, level, kind), MobCategory.MONSTER)
                        .sized(1.3F, 3.1F).clientTrackingRange(10);
                return (kind == BossKind.VITALYS ? builder.fireImmune() : builder).build(kind.id());
            }));
        }
    }

    public static final RegistryObject<EntityType<BossPropEntity>> BOSS_PROP = ENTITIES.register("boss_prop",
            () -> EntityType.Builder.<BossPropEntity>of(BossPropEntity::new, MobCategory.MISC).sized(1.0F, 1.6F).noSave().noSummon().fireImmune().clientTrackingRange(8).build("boss_prop"));
    public static final RegistryObject<EntityType<DungeonMerchantEntity>> DUNGEON_MERCHANT = ENTITIES.register("dungeon_merchant",
            () -> EntityType.Builder.<DungeonMerchantEntity>of(DungeonMerchantEntity::new, MobCategory.MISC).sized(0.8F, 2.1F).fireImmune().clientTrackingRange(8).build("dungeon_merchant"));

    public static final RegistryObject<EntityType<HomeGuardEntity>> HOME_GUARD = ENTITIES.register("home_guard",
            () -> EntityType.Builder.<HomeGuardEntity>of(HomeGuardEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).noSave().noSummon().clientTrackingRange(10).build("home_guard"));

    private ModEntities() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        BOSSES.forEach((kind, type) -> event.put(type.get(), GuardianBossEntity.attributes(kind).build()));
        MOUNTS.forEach((kind, type) -> event.put(type.get(), MountEntity.attributes(kind).build()));
        event.put(GUARDIAN_GOLEM.get(), GolemEntity.attributes().build());
        event.put(ELEPHANT.get(), ElephantEntity.attributes().build());
        event.put(HOME_GUARD.get(), HomeGuardEntity.attributes().build());
        event.put(DUNGEON_MERCHANT.get(), Mob.createMobAttributes().build());
        event.put(SNAIL.get(), PetEntity.attributes(false).build());
        event.put(CORRUPTED_ZOMBIE.get(), CorruptedZombie.attributes().build());
        event.put(CORRUPTED_SKELETON.get(), CorruptedSkeleton.attributes().build());
        event.put(CORRUPTED_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(CRAB.get(), PetEntity.attributes(true).build());
    }

    @SubscribeEvent
    public static void onPlacements(SpawnPlacementRegisterEvent event) {
        event.register(CORRUPTED_ZOMBIE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CORRUPTED_SKELETON.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CORRUPTED_SLIME.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CorruptedSlime::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        MOUNTS.values().forEach(type -> event.register(type.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MountEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
        event.register(ELEPHANT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElephantEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SNAIL.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PetEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
