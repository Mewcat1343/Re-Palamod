package net.mew.repalamod.content.machine;

import net.mew.repalamod.registry.ModItems;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.RegistryObject;

import org.jetbrains.annotations.Nullable;

/** Crushes fruits into metal. Each fruit needs its own mixed coal, and what is made waits inside until its line is chosen. */
public class CrusherBlockEntity extends MachineBlockEntity {
    /** The wiki gives the pairs. How many fruits make one result is not published: this number is a choice of this mod. */
    public enum Line {
        EGGPLANT(ModItems.EGGPLANT, ModItems.GOLD_MIXED_COAL, ModItems.AMETHYST_INGOT, 0xFFB41CFF),
        CHERVIL(ModItems.CHERVIL, ModItems.AMETHYST_COAL, ModItems.TITANE_INGOT, 0xFF808080),
        KIWANO(ModItems.KIWANO, ModItems.TITANE_COAL, ModItems.PALADIUM_INGOT, 0xFFEF3926),
        ORANGEBLUE(ModItems.ORANGEBLUE, ModItems.PALADIUM_COAL, ModItems.ENDIUM_NUGGET, 0xFF2454FF);

        public static final Line[] VALUES = values();
        public final RegistryObject<Item> fruit, coal, result;
        public final int color;

        Line(RegistryObject<Item> fruit, RegistryObject<Item> coal, RegistryObject<Item> result, int color) {
            this.fruit = fruit;
            this.coal = coal;
            this.result = result;
            this.color = color;
        }

        @Nullable
        static Line ofFruit(ItemStack stack) {
            for (Line line : VALUES) {
                if (stack.is(line.fruit.get())) return line;
            }
            return null;
        }

        @Nullable
        static Line ofCoal(ItemStack stack) {
            for (Line line : VALUES) {
                if (stack.is(line.coal.get())) return line;
            }
            return null;
        }
    }

    public static final int INPUT = 0, FUEL = 1, OUTPUT = 2, SLOTS = 3;
    /** Fruits for one result. One coal crushes as many. */
    public static final int FRUITS = 16;
    private static final int TICKS_PER_FRUIT = 20, MAX_FUEL = 64 * FRUITS, MAX_STOCK = 64, LINES = Line.values().length;
    static final int FUEL_DATA = 0, FRUIT_DATA = LINES, STOCK_DATA = 2 * LINES, CHOICE_DATA = 3 * LINES, WORK_DATA = CHOICE_DATA + 1, DATA = WORK_DATA + 1;

    private final int[] fuel = new int[LINES], fruits = new int[LINES], stock = new int[LINES];
    private int choice, work;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index < FRUIT_DATA) return fuel[index];
            if (index < STOCK_DATA) return fruits[index - FRUIT_DATA];
            if (index < CHOICE_DATA) return stock[index - STOCK_DATA];
            return index == CHOICE_DATA ? choice : work;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public CrusherBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.CRUSHER.get(), pos, state, SLOTS);
    }

    @Override
    public ContainerData data() {
        return data;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT -> Line.ofFruit(stack) != null;
            case FUEL -> Line.ofCoal(stack) != null;
            default -> true;
        };
    }

    @Override
    protected boolean isOutput(int slot) {
        return slot == OUTPUT;
    }

    void choose(int line) {
        choice = line;
        setChanged();
    }

    @Override
    protected void serverTick(ServerLevel level) {
        burn();
        boolean working = crush(level);
        deliver();
        if (getBlockState().getValue(CrusherBlock.LIT) != working) {
            level.setBlock(worldPosition, getBlockState().setValue(CrusherBlock.LIT, working), Block.UPDATE_ALL);
        }
    }

    private void burn() {
        Line line = Line.ofCoal(items.getStackInSlot(FUEL));
        if (line == null || fuel[line.ordinal()] + FRUITS > MAX_FUEL) return;
        items.extractItem(FUEL, 1, false);
        fuel[line.ordinal()] += FRUITS;
    }

    private boolean crush(ServerLevel level) {
        Line line = Line.ofFruit(items.getStackInSlot(INPUT));
        if (line == null || fuel[line.ordinal()] == 0 || stock[line.ordinal()] >= MAX_STOCK) {
            work = 0;
            return false;
        }
        if (++work < TICKS_PER_FRUIT) return true;
        work = 0;
        int i = line.ordinal();
        items.extractItem(INPUT, 1, false);
        fuel[i]--;
        if (++fruits[i] >= FRUITS) {
            fruits[i] = 0;
            stock[i]++;
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 0.8F);
        }
        setChanged();
        return true;
    }

    /** Moves the results of the chosen line to the output, as long as it is empty or holds the same. */
    private void deliver() {
        if (stock[choice] == 0) return;
        ItemStack left = items.insertItem(OUTPUT, new ItemStack(Line.VALUES[choice].result.get(), stock[choice]), false);
        if (left.getCount() == stock[choice]) return;
        stock[choice] = left.getCount();
        setChanged();
    }

    /** What is ready but not in the output yet is not lost with the block. */
    @Override
    void dropContent() {
        super.dropContent();
        for (Line line : Line.VALUES) {
            if (stock[line.ordinal()] > 0) Block.popResource(level, worldPosition, new ItemStack(line.result.get(), stock[line.ordinal()]));
            int coal = fuel[line.ordinal()] / FRUITS;
            if (coal > 0) Block.popResource(level, worldPosition, new ItemStack(line.coal.get(), coal));
        }
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putIntArray("Fuel", fuel);
        tag.putIntArray("Fruits", fruits);
        tag.putIntArray("Stock", stock);
        tag.putInt("Choice", choice);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        read(tag, "Fuel", fuel);
        read(tag, "Fruits", fruits);
        read(tag, "Stock", stock);
        choice = Math.floorMod(tag.getInt("Choice"), LINES);
    }

    private static void read(CompoundTag tag, String key, int[] target) {
        int[] saved = tag.getIntArray(key);
        System.arraycopy(saved, 0, target, 0, Math.min(saved.length, target.length));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CrusherMenu(id, inventory, this);
    }
}
