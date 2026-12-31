package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.machine.MachineBlockEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Up to three mini golems that eat a kibble each every eight minutes, and give the metal that was asked. */
public class GuardianBoxEntity extends MachineBlockEntity {
    public static final int GOLEMS = 3, FOOD = 3, OUTPUT = 6, SLOTS = 11, DELAY = 9600;
    static final int CHOICE_DATA = 0, BEST_DATA = 1, DELAY_DATA = 2, DATA = 3;
    private int choice, delay = DELAY;
    private boolean whole;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == CHOICE_DATA ? choice : index == BEST_DATA ? best() : delay;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public GuardianBoxEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.GUARDIAN_BOX.get(), pos, state, SLOTS);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("golem.repalamod.box");
    }

    @Override
    public ContainerData data() {
        return data;
    }

    /** Only a golem which learnt to live in a box. */
    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (slot < GOLEMS) return stack.is(ModItems.MINI_GOLEM.get()) && GolemItems.read(stack) != null && GolemItems.read(stack).has(GolemSkill.INBOX);
        return slot >= OUTPUT || stack.is(ModItems.GOLEM_FOOD.get());
    }

    @Override
    protected int slotLimit(int slot) {
        return slot < GOLEMS ? 1 : 64;
    }

    @Override
    protected boolean isOutput(int slot) {
        return slot >= OUTPUT;
    }

    @Override
    protected boolean byHandOnly(int slot) {
        return slot < GOLEMS;
    }

    @Nullable
    private GolemSheet golem(int slot) {
        return GolemItems.read(items.getStackInSlot(slot));
    }

    /** The best metal that all of them can make, -1 when there is none. */
    int best() {
        int best = GolemMetal.VALUES.length;
        for (int slot = 0; slot < GOLEMS; slot++) {
            GolemSheet golem = golem(slot);
            if (golem != null) best = Math.min(best, golem.best() == null ? -1 : golem.best().ordinal());
        }
        return best == GolemMetal.VALUES.length ? -1 : best;
    }

    void choose(int metal) {
        choice = metal;
        setChanged();
    }

    /** Ready to eat at once in the tests and the photos. */
    public void hurry() {
        delay = 1;
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (level.getGameTime() % 20 == 0) whole = GolemBlocks.Box.SHAPE.isValid(level, worldPosition);
        if (!whole || !Profiles.server().is(Toggle.GOLEMS)) return;
        if (delay > 0) {
            delay--;
            if (delay % 200 == 0) setChanged();
        }
        if (delay > 0) return;
        int best = best();
        if (best < 0) return;
        GolemMetal metal = GolemMetal.VALUES[Math.min(best, choice)];
        boolean worked = false;
        for (int slot = 0; slot < GOLEMS; slot++) worked |= work(slot, metal);
        if (!worked) return;
        delay = DELAY;
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.BLOCKS, 0.4F, 1.4F);
    }

    private boolean work(int slot, GolemMetal metal) {
        GolemSheet golem = golem(slot);
        int food = food();
        if (golem == null || golem.durability <= 0 || food < 0 || !store(metal.made(), true)) return false;
        store(metal.made(), false);
        items.getStackInSlot(food).shrink(1);
        golem.durability--;
        GolemItems.write(items.getStackInSlot(slot), golem);
        return true;
    }

    private int food() {
        for (int slot = OUTPUT - 1; slot >= FOOD; slot--) if (!items.getStackInSlot(slot).isEmpty()) return slot;
        return -1;
    }

    private boolean store(ItemStack made, boolean simulate) {
        for (int slot = OUTPUT; slot < SLOTS && !made.isEmpty(); slot++) made = items.insertItem(slot, made, simulate);
        return made.isEmpty();
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putInt("Choice", choice);
        tag.putInt("Delay", delay);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        choice = Math.floorMod(tag.getInt("Choice"), GolemMetal.VALUES.length);
        if (tag.contains("Delay")) delay = Math.max(0, Math.min(DELAY, tag.getInt("Delay")));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (player instanceof ServerPlayer opener) Milestones.reach(opener, "guardian_box");
        return new GuardianBoxMenu(id, inventory, this);
    }
}
