package net.mew.repalamod;

import it.unimi.dsi.fastutil.ints.IntObjectImmutablePair;
import it.unimi.dsi.fastutil.ints.IntObjectPair;

import net.mew.repalamod.content.corruption.Corruption;
import net.mew.repalamod.content.backpack.BackpackMenuTypes;
import net.mew.repalamod.content.furnace.PalafurnaceRegistry;
import net.mew.repalamod.content.grinder.GrinderRegistry;
import net.mew.repalamod.content.armor.Jetpacks;
import net.mew.repalamod.content.dungeon.DungeonStructure;
import net.mew.repalamod.content.expedition.ExpeditionNetwork;
import net.mew.repalamod.content.gadget.Radios;
import net.mew.repalamod.content.golem.Golems;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.lucky.LuckyOpenings;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.modifier.ModLootModifiers;
import net.mew.repalamod.content.mount.Mounts;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModFluids;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.mew.repalamod.registry.ModTabs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.registry.ModEffects;
import net.mew.repalamod.worldgen.ProfileRatePlacement;
import net.mew.repalamod.worldgen.StructureFeature;
import net.mew.repalamod.worldgen.Treasure;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

@Mod(RepalamodMod.MODID)
public class RepalamodMod {

    public static final String MODID = "repalamod";
    public static final Logger LOGGER = LogManager.getLogger(RepalamodMod.class);

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel PACKET_HANDLER = NetworkRegistry.newSimpleChannel(
            id(MODID),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int messageID = 0;

    public static <T> void addNetworkMessage(Class<T> messageType,
                                             BiConsumer<T, FriendlyByteBuf> encoder,
                                             Function<FriendlyByteBuf, T> decoder,
                                             BiConsumer<T, Supplier<NetworkEvent.Context>> messageConsumer) {
        PACKET_HANDLER.registerMessage(messageID, messageType, encoder, decoder, messageConsumer);
        messageID++;
    }

    private static final Queue<IntObjectPair<Runnable>> workToBeScheduled = new ConcurrentLinkedQueue<>();
    private static final PriorityQueue<TickTask> workQueue =
            new PriorityQueue<>(Comparator.comparingInt(TickTask::getTick));

    public static void queueServerWork(int delay, Runnable action) {
        if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER) {
            workToBeScheduled.add(new IntObjectImmutablePair<>(delay, action));
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        int currentTick = event.getServer().getTickCount();

        IntObjectPair<Runnable> work;
        while ((work = workToBeScheduled.poll()) != null) {
            workQueue.add(new TickTask(currentTick + work.leftInt(), work.right()));
        }

        while (!workQueue.isEmpty() && currentTick >= workQueue.peek().getTick()) {
            workQueue.poll().run();
        }
    }

    /** Without a parameter: the versions of Forge before 47.3 give none, and would not load the mod. */
    @SuppressWarnings("removal")
    public RepalamodMod() {
        MinecraftForge.EVENT_BUS.register(this);
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        DecorBlocks.load();
        for (DeferredRegister<?> register : List.of(ModSounds.SOUNDS, ModEffects.EFFECTS, ModBlocks.BLOCKS, ModBlocks.BLOCK_ITEMS, ModItems.ITEMS,
                ModTabs.TABS, ModFluids.FLUID_TYPES, ModFluids.FLUIDS, ModEntities.ENTITIES, StructureFeature.FEATURES, DungeonStructure.TYPES, DungeonStructure.PIECES, ProfileRatePlacement.TYPES, Treasure.TYPES,
                BackpackMenuTypes.MENUS, PalafurnaceRegistry.BLOCK_ENTITIES, PalafurnaceRegistry.MENUS,
                MachineRegistry.BLOCK_ENTITIES, MachineRegistry.MENUS, MachineRegistry.RECIPE_TYPES, MachineRegistry.RECIPE_SERIALIZERS,
                GrinderRegistry.BLOCK_ENTITIES, GrinderRegistry.MENUS, GrinderRegistry.RECIPE_TYPES, GrinderRegistry.RECIPE_SERIALIZERS,
                ModLootModifiers.LOOT_MODIFIERS)) {
            register.register(bus);
        }

        Profiles.registerPacket();
        Jobs.registerPacket();
        Mounts.register();
        Golems.registerPacket();
        Jetpacks.registerPacket();
        ExpeditionNetwork.registerPackets();
        addNetworkMessage(Corruption.Shown.class, Corruption.Shown::write, Corruption.Shown::new, (message, sent) -> {
            if (sent.get().getDirection().getReceptionSide().isClient()) sent.get().enqueueWork(() -> Corruption.onLevel.accept(message.level()));
            sent.get().setPacketHandled(true);
        });
        addNetworkMessage(Corruption.Stain.class, Corruption.Stain::write, Corruption.Stain::new, (message, sent) -> {
            if (sent.get().getDirection().getReceptionSide().isClient()) sent.get().enqueueWork(() -> Corruption.onStain.accept(message.player(), message.on()));
            sent.get().setPacketHandled(true);
        });
        Radios.registerPackets();
        net.mew.repalamod.content.gadget.ChunkAnalysis.registerPackets();
        Hub.registerPackets();
        LuckyOpenings.registerPackets();

        if (ModList.get().isLoaded("curios")) {
            MinecraftForge.EVENT_BUS.register(new net.mew.repalamod.compat.curios.CuriosRingRepair());
        }
    }
}
