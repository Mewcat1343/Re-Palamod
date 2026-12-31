package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.machine.MachineBlockEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/** Cooks a fibre, a mineral and a protein into kibbles. The better they go together, the more it makes. */
public class FoodMachineEntity extends MachineBlockEntity {
    public static final int LAVA = 0, FIBRE = 1, MINERAL = 2, PROTEIN = 3, OUTPUT = 4, SLOTS = 8;
    /** A bucket fills two hundredths of the tank and cooks forty times. */
    public static final int TANK = 2000, BUCKET = 40, COOKING = 7;
    public static final int SNACK = 5, MEAL = 8, FEAST = 16;
    /** What each ingredient is for: 1 the snack, 2 the meal, 3 the feast. */
    public static final List<Map<Item, Integer>> INGREDIENTS = List.of(
            Map.of(Items.MELON_SLICE, 1, Items.PUMPKIN, 1, Items.SUGAR_CANE, 1, Items.NETHER_WART, 2, Items.POTATO, 2, Items.CARROT, 2, Items.APPLE, 3, Items.WHEAT, 3),
            Map.of(Items.COBBLESTONE, 1, Items.STONE, 1, Items.GRAVEL, 2, Items.MOSSY_COBBLESTONE, 3),
            Map.of(Items.ROTTEN_FLESH, 1, Items.BEEF, 2, Items.CHICKEN, 2, Items.PORKCHOP, 2, Items.EGG, 2, Items.COD, 3, Items.SALMON, 3));

    private int lava, fire, cooking;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? lava : fire;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 2;
        }
    };

    public FoodMachineEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.FOOD_MACHINE.get(), pos, state, SLOTS);
    }

    @Override
    public ContainerData data() {
        return data;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (slot == LAVA) return stack.is(Items.LAVA_BUCKET) || stack.is(Items.BUCKET);
        return slot >= OUTPUT || INGREDIENTS.get(slot - FIBRE).containsKey(stack.getItem());
    }

    @Override
    protected boolean isOutput(int slot) {
        return slot >= OUTPUT || slot == LAVA && items.getStackInSlot(LAVA).is(Items.BUCKET);
    }

    @Override
    protected int slotLimit(int slot) {
        return slot == LAVA ? 1 : 64;
    }

    /** How many kibbles these three make: 0 when they do not go together. */
    public static int kibbles(ItemStack fibre, ItemStack mineral, ItemStack protein) {
        int[] found = new int[4];
        ItemStack[] three = {fibre, mineral, protein};
        for (int i = 0; i < 3; i++) {
            Integer kind = INGREDIENTS.get(i).get(three[i].getItem());
            if (kind == null) return 0;
            found[kind]++;
        }
        return found[3] >= 1 && found[2] >= 1 ? FEAST : found[2] >= 2 && found[1] >= 1 ? MEAL : found[1] >= 2 ? SNACK : 0;
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (items.getStackInSlot(LAVA).is(Items.LAVA_BUCKET) && lava + BUCKET <= TANK) {
            lava += BUCKET;
            items.setStackInSlot(LAVA, new ItemStack(Items.BUCKET));
            level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.6F, 1);
        }
        if (fire > 0 && --fire == 0) {
            store(new ItemStack(ModItems.GOLEM_FOOD.get(), cooking), false);
            cooking = 0;
            setChanged();
            return;
        }
        if (fire > 0 || lava == 0) return;
        int made = kibbles(items.getStackInSlot(FIBRE), items.getStackInSlot(MINERAL), items.getStackInSlot(PROTEIN));
        if (made == 0 || !store(new ItemStack(ModItems.GOLEM_FOOD.get(), made), true)) return;
        for (int slot = FIBRE; slot <= PROTEIN; slot++) items.extractItem(slot, 1, false);
        cooking = made;
        fire = COOKING;
        lava--;
        setChanged();
    }

    private boolean store(ItemStack made, boolean simulate) {
        for (int slot = OUTPUT; slot < SLOTS && !made.isEmpty(); slot++) made = items.insertItem(slot, made, simulate);
        return made.isEmpty();
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putInt("Lava", lava);
        tag.putInt("Fire", fire);
        tag.putInt("Cooking", cooking);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        lava = Math.max(0, Math.min(TANK, tag.getInt("Lava")));
        fire = tag.getInt("Fire");
        cooking = tag.getInt("Cooking");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FoodMachineMenu(id, inventory, this);
    }
}
