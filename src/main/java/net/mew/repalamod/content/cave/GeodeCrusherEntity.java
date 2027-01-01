package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/** The crusher of geodes: opens them alone, with mixed coal. Its slots, its pace, its fuel and its three modules are those of Paladium. */
public class GeodeCrusherEntity extends GeodeMachineEntity {
    public static final int INPUTS = 3, FUEL = 3, OUTPUT = 4, OUTPUTS = 12, MODULE = 16, SLOTS = 19;
    /** Geodes for one coal. */
    public static final int FUEL_WORTH = 16;
    private static final int TIME = 60, FREE_OUTPUTS = 3;
    /** Faster, more room, more loot. */
    public static final List<RegistryObject<Item>> MODULES = List.of(ModItems.PRODUCTION_MODULE, ModItems.STORAGE_MODULE, ModItems.LOOT_MODULE);

    private int fuel;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> time();
                default -> fuel;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 3;
        }
    };

    public GeodeCrusherEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.GEODE_CRUSHER.get(), pos, state, SLOTS);
    }

    @Override
    public ContainerData data() {
        return data;
    }

    private boolean has(int module) {
        return !items.getStackInSlot(MODULE + module).isEmpty();
    }

    private int time() {
        return has(0) ? Math.round(TIME / 1.1F) : TIME;
    }

    private int outputs() {
        return has(1) ? OUTPUTS : FREE_OUTPUTS;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (slot < INPUTS) return raw(stack);
        if (slot == FUEL) return stack.is(ModItems.GOLD_MIXED_COAL.get());
        if (slot < MODULE) return stack.getItem() instanceof GeodeItem geode && geode.opened;
        return stack.is(MODULES.get(slot - MODULE).get());
    }

    @Override
    protected boolean isOutput(int slot) {
        return slot >= OUTPUT && slot < MODULE;
    }

    @Override
    protected boolean byHandOnly(int slot) {
        return slot >= MODULE;
    }

    @Override
    protected int slotLimit(int slot) {
        return slot >= MODULE ? 1 : 64;
    }

    private ItemStack open(ItemStack geode) {
        ItemStack opened = new ItemStack(((GeodeItem) geode.getItem()).rarity.opened());
        if (has(2)) opened.getOrCreateTag().putBoolean(GeodeItem.RICH, true);
        return opened;
    }

    /** Puts it in the first slot that takes it. */
    private boolean store(ItemStack stack, boolean simulate) {
        for (int slot = OUTPUT; slot < OUTPUT + outputs() && !stack.isEmpty(); slot++) stack = items.insertItem(slot, stack, simulate);
        return stack.isEmpty();
    }

    @Override
    protected void serverTick(ServerLevel level) {
        int input = 0;
        while (input < INPUTS && items.getStackInSlot(input).isEmpty()) input++;
        boolean able = input < INPUTS && store(open(items.getStackInSlot(input)), true);
        if (able && fuel == 0 && !items.extractItem(FUEL, 1, false).isEmpty()) fuel = FUEL_WORTH;
        if (!able || fuel == 0) {
            progress = 0;
            working(false);
            return;
        }
        working(true);
        if (progress++ == 0) level.playSound(null, worldPosition, ModSounds.GEODE_CRUSHER.get(), SoundSource.BLOCKS, 0.8F, 1);
        if (progress < time()) return;
        store(open(items.getStackInSlot(input)), false);
        items.extractItem(input, 1, false);
        level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25F, 1.6F);
        fuel--;
        progress = 0;
        setChanged();
    }

    @Override
    public String model() {
        return "cave/geode_crusher";
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        super.saveMachine(tag);
        tag.putInt("Fuel", fuel);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        super.loadMachine(tag);
        fuel = tag.getInt("Fuel");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GeodeCrusherMenu(id, inventory, this);
    }
}
