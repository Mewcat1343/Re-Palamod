package net.mew.repalamod.content.corruption;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What the corruption took in a chunk and that its block cannot tell by itself: stairs, planks, flowers, what the players built. Saved with the chunk. */
public final class CorruptedMemory implements ICapabilitySerializable<CompoundTag> {
    private static final Capability<CorruptedMemory> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});
    private static final int DEEPEST = 2048;

    private final Int2ObjectMap<BlockState> states = new Int2ObjectOpenHashMap<>(0);
    private final LazyOptional<CorruptedMemory> own = LazyOptional.of(() -> this);

    private CorruptedMemory() {}

    public static CorruptedMemory of(LevelChunk chunk) {
        return chunk.getCapability(CAPABILITY).orElseThrow(IllegalStateException::new);
    }

    private static int key(BlockPos pos) {
        return pos.getY() + DEEPEST << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
    }

    public boolean isEmpty() {
        return states.isEmpty();
    }

    void put(BlockPos pos, BlockState state) {
        states.put(key(pos), state);
    }

    @Nullable
    BlockState take(BlockPos pos) {
        return states.remove(key(pos));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return CAPABILITY.orEmpty(capability, own);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (states.isEmpty()) return tag;
        List<BlockState> palette = new ArrayList<>();
        Int2ObjectMap<BlockState> all = states;
        var places = new java.util.IdentityHashMap<BlockState, Integer>();
        int[] at = new int[all.size()], what = new int[all.size()];
        int i = 0;
        for (var entry : all.int2ObjectEntrySet()) {
            at[i] = entry.getIntKey();
            what[i++] = places.computeIfAbsent(entry.getValue(), state -> {
                palette.add(state);
                return palette.size() - 1;
            });
        }
        ListTag names = new ListTag();
        palette.forEach(state -> names.add(NbtUtils.writeBlockState(state)));
        tag.put("Palette", names);
        tag.putIntArray("At", at);
        tag.putIntArray("What", what);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        states.clear();
        List<BlockState> palette = new ArrayList<>();
        for (Tag each : tag.getList("Palette", Tag.TAG_COMPOUND)) palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) each));
        int[] at = tag.getIntArray("At"), what = tag.getIntArray("What");
        for (int i = 0; i < Math.min(at.length, what.length); i++) if (what[i] >= 0 && what[i] < palette.size()) states.put(at[i], palette.get(what[i]));
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
    public static final class Attachment {
        private Attachment() {}

        @SubscribeEvent
        public static void onChunk(AttachCapabilitiesEvent<LevelChunk> event) {
            CorruptedMemory memory = new CorruptedMemory();
            event.addCapability(RepalamodMod.id("corruption"), memory);
            event.addListener(memory.own::invalidate);
        }
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegister(RegisterCapabilitiesEvent event) {
            event.register(CorruptedMemory.class);
        }
    }
}
