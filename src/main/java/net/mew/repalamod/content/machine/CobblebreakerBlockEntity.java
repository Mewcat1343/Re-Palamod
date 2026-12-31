package net.mew.repalamod.content.machine;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public class CobblebreakerBlockEntity extends MachineBlockEntity {
    public static final ResourceLocation RESULTS = RepalamodMod.id("gameplay/cobblebreaker");
    public static final int INPUT = 0, UPGRADE = 1, FIRST_OUTPUT = 2;
    /** One output each, from the most common to the rarest. */
    public static final List<RegistryObject<Item>> PARTICLES = List.of(ModItems.IRON_PARTICLES, ModItems.GOLD_PARTICLES, ModItems.DIAMOND_PARTICLES,
            ModItems.AMETHYST_PARTICLES, ModItems.TITANE_PARTICLES, ModItems.PALADIUM_PARTICLES);
    public static final int SLOTS = FIRST_OUTPUT + PARTICLES.size();
    private static final float TICKS_PER_BLOCK = 20.0F;

    private float progress;
    /** What the last block gave and that still has no room. Nothing else is broken until then: a new draw would only favour the rare particles. */
    private final List<ItemStack> waiting = new ArrayList<>();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return Math.round(progress / TICKS_PER_BLOCK * 100.0F);
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 1;
        }
    };

    public CobblebreakerBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.COBBLEBREAKER.get(), pos, state, SLOTS);
    }

    @Override
    public ContainerData data() {
        return data;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT -> stack.is(Tags.Items.COBBLESTONE);
            case UPGRADE -> CobblebreakerBlock.Upgrade.of(stack) != CobblebreakerBlock.Upgrade.NONE;
            default -> isOutput(slot, stack);
        };
    }

    @Override
    protected boolean isOutput(int slot) {
        return slot >= FIRST_OUTPUT;
    }

    @Override
    protected boolean byHandOnly(int slot) {
        return slot == UPGRADE;
    }

    @Override
    protected int slotLimit(int slot) {
        return slot == UPGRADE ? 1 : 64;
    }

    @Override
    protected void slotChanged(int slot) {
        if (slot != UPGRADE || level == null || level.isClientSide) return;
        CobblebreakerBlock.Upgrade upgrade = upgrade();
        BlockState state = getBlockState();
        if (state.getValue(CobblebreakerBlock.UPGRADE) != upgrade) level.setBlock(worldPosition, state.setValue(CobblebreakerBlock.UPGRADE, upgrade), Block.UPDATE_ALL);
    }

    private CobblebreakerBlock.Upgrade upgrade() {
        return CobblebreakerBlock.Upgrade.of(items.getStackInSlot(UPGRADE));
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (!waiting.isEmpty()) {
            waiting.replaceAll(result -> store(result));
            waiting.removeIf(ItemStack::isEmpty);
            if (!waiting.isEmpty()) return;
            setChanged();
        }
        if (items.getStackInSlot(INPUT).isEmpty()) {
            progress = 0;
            return;
        }
        progress += upgrade().speed;
        if (progress < TICKS_PER_BLOCK) return;
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition)).create(LootContextParamSets.CHEST);
        progress -= TICKS_PER_BLOCK;
        items.extractItem(INPUT, 1, false);
        for (ItemStack result : level.getServer().getLootData().getLootTable(RESULTS).getRandomItems(params)) {
            if (hasOutput(result)) waiting.add(result);
            else Block.popResource(level, worldPosition.above(), result); // added to the loot table by a data pack
        }
    }

    @Override
    void dropContent() {
        super.dropContent();
        waiting.forEach(stack -> Block.popResource(level, worldPosition, stack));
        waiting.clear();
    }

    private static boolean hasOutput(ItemStack stack) {
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) if (isOutput(slot, stack)) return true;
        return false;
    }

    /** Particles of the Java edition or nuggets of the other: what a world gave before a change of setting still fits. */
    private static boolean isOutput(int slot, ItemStack stack) {
        ItemStack particle = new ItemStack(PARTICLES.get(slot - FIRST_OUTPUT).get());
        return stack.is(particle.getItem()) || stack.is(BedrockContent.of(particle).getItem());
    }

    /** Returns what did not fit. */
    private ItemStack store(ItemStack stack) {
        for (int slot = FIRST_OUTPUT; slot < SLOTS && !stack.isEmpty(); slot++) stack = items.insertItem(slot, stack, false);
        return stack;
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putFloat("Progress", progress);
        ListTag list = new ListTag();
        waiting.forEach(stack -> list.add(stack.save(new CompoundTag())));
        tag.put("Waiting", list);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        progress = tag.getFloat("Progress");
        waiting.clear();
        tag.getList("Waiting", Tag.TAG_COMPOUND).forEach(saved -> waiting.add(ItemStack.of((CompoundTag) saved)));
        waiting.removeIf(ItemStack::isEmpty);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CobblebreakerMenu(id, inventory, items, data, worldPosition);
    }
}
