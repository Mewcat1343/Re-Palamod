package net.mew.repalamod.content.grinder;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.ArmorItem;
import net.mew.repalamod.registry.ModTags;
import net.mew.repalamod.content.rune.RuneItem;
import net.mew.repalamod.content.rune.Rune;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.content.modifier.Modifier;
import net.mew.repalamod.content.modifier.Modifiers;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

public class GrinderBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT = 0, PATTERN = 1, SOCKET = 2, OUTPUT = 3, TOOL = 4, MODIFIER = 5, UPGRADE_OUT = 6;
    public static final int SLOTS = 7;
    public static final int MAX = 100, MELT_TICKS = 16, CRAFT_TICKS = 140, ASSEMBLE_TICKS = 40, UPGRADE_TICKS = 60;
    /** Molten metal spent to fix a head on its handle. */
    public static final int ASSEMBLY_COST = 1;

    private int tank, tankType, meltProgress, craftProgress, craftTotal = CRAFT_TICKS, upgradeProgress;
    private boolean formed, checked;

    public final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case INPUT -> {
                    GrinderMetal metal = GrinderMetal.of(stack);
                    yield metal != null && (tankType == 0 || tankType == metal.index());
                }
                case PATTERN -> level != null && (GrinderRecipes.isPattern(level, stack) || GrinderRecipes.isHead(level, stack));
                case SOCKET -> stack.is(ModItems.SOCKET.get()) || level != null && GrinderRecipes.isHandle(level, stack);
                case TOOL -> Modifiers.isTool(stack) || stack.is(ModTags.DUNGEON_GEAR);
                case MODIFIER -> Modifier.of(stack) != null || stack.getItem() instanceof RuneItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == PATTERN || slot == TOOL ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> tank;
                case 1 -> tankType;
                case 2 -> meltProgress;
                case 3 -> craftProgress;
                case 4 -> formed ? 1 : 0;
                case 5 -> craftTotal;
                case 6 -> upgradeProgress;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> tank = value;
                case 1 -> tankType = value;
                case 2 -> meltProgress = value;
                case 3 -> craftProgress = value;
                case 4 -> formed = value != 0;
                case 5 -> craftTotal = value;
                case 6 -> upgradeProgress = value;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 7;
        }
    };

    public GrinderBlockEntity(BlockPos pos, BlockState state) {
        super(GrinderRegistry.GRINDER_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GrinderBlockEntity be) {
        if (!be.checked || level.getGameTime() % 20 == 0) {
            be.formed = GrinderStructure.isValid(level, pos);
            be.checked = true;
        }
        if (!be.formed) {
            be.meltProgress = 0;
            be.craftProgress = 0;
            be.upgradeProgress = 0;
            return;
        }
        be.melt();
        be.craft();
        be.upgrade();
    }

    private void melt() {
        GrinderMetal metal = GrinderMetal.of(items.getStackInSlot(INPUT));
        int ingots = metal == null ? 0 : metal.meltsInto(items.getStackInSlot(INPUT));
        if (metal == null || tank + ingots > MAX || (tankType != 0 && tankType != metal.index())) {
            meltProgress = 0;
            return;
        }
        if (++meltProgress < MELT_TICKS) return;
        meltProgress = 0;
        items.extractItem(INPUT, 1, false);
        tank += ingots;
        tankType = metal.index();
        setChanged();
    }

    private void craft() {
        ItemStack top = items.getStackInSlot(PATTERN);
        if (GrinderRecipes.isHead(level, top)) {
            assemble();
            return;
        }
        craftTotal = CRAFT_TICKS;
        GrindingRecipe recipe = GrinderRecipes.grinding(level, top, GrinderMetal.byIndex(tankType));
        if (recipe == null || tank < recipe.cost() || !items.getStackInSlot(SOCKET).is(ModItems.SOCKET.get())) {
            craftProgress = 0;
            return;
        }
        ItemStack result = recipe.result().copy();
        ItemStack out = items.getStackInSlot(OUTPUT);
        boolean room = out.isEmpty()
                || (ItemStack.isSameItemSameTags(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize());
        if (result.isEmpty() || !room) {
            craftProgress = 0;
            return;
        }
        if (++craftProgress < CRAFT_TICKS) return;
        craftProgress = 0;
        spend(recipe.cost());
        if (out.isEmpty()) {
            items.setStackInSlot(OUTPUT, result);
        } else {
            out.grow(result.getCount());
            items.setStackInSlot(OUTPUT, out);
        }
        setChanged();
    }

    private void spend(int metal) {
        tank = Math.max(0, tank - metal);
        if (tank == 0) tankType = 0;
    }

    private void assemble() {
        craftTotal = ASSEMBLE_TICKS;
        ItemStack result = GrinderRecipes.assemble(level, items.getStackInSlot(PATTERN), items.getStackInSlot(SOCKET));
        if (result.isEmpty() || tank < ASSEMBLY_COST || !items.getStackInSlot(OUTPUT).isEmpty()) {
            craftProgress = 0;
            return;
        }
        if (++craftProgress < ASSEMBLE_TICKS) return;
        craftProgress = 0;
        spend(ASSEMBLY_COST);
        items.extractItem(PATTERN, 1, false);
        items.extractItem(SOCKET, 1, false);
        items.setStackInSlot(OUTPUT, result);
        setChanged();
    }

    /** Open to the tests. */
    public void upgrade() {
        ItemStack tool = items.getStackInSlot(TOOL);
        if (items.getStackInSlot(MODIFIER).getItem() instanceof RuneItem) {
            merge(tool, Rune.of(items.getStackInSlot(MODIFIER)));
            return;
        }
        Modifier modifier = Modifier.of(items.getStackInSlot(MODIFIER));
        if (!Profiles.server().is(Toggle.TOOL_MODIFIERS) || tool.isEmpty() || modifier == null || !Modifiers.canAdd(tool, modifier)
                || !items.getStackInSlot(UPGRADE_OUT).isEmpty()) {
            upgradeProgress = 0;
            return;
        }
        if (++upgradeProgress < UPGRADE_TICKS) return;
        upgradeProgress = 0;
        ItemStack result = items.extractItem(TOOL, 1, false);
        Modifiers.add(result, modifier);
        items.extractItem(MODIFIER, 1, false);
        items.setStackInSlot(UPGRADE_OUT, result);
        setChanged();
    }

    /** A rune goes in a piece of dungeon equipment for good, in as much molten paladium as the piece is made of. */
    private void merge(ItemStack gear, @Nullable Rune rune) {
        int cost = gear.getItem() instanceof ArmorItem armor ? runeCost(armor.getType()) : 0;
        if (!Profiles.server().is(Toggle.RUNES) || rune == null || cost == 0 || !Rune.canTake(gear) || tankType != GrinderMetal.PALADIUM.index() || tank < cost || !items.getStackInSlot(UPGRADE_OUT).isEmpty()) {
            upgradeProgress = 0;
            return;
        }
        if (++upgradeProgress < UPGRADE_TICKS) return;
        upgradeProgress = 0;
        spend(cost);
        ItemStack result = items.extractItem(TOOL, 1, false);
        rune.write(result);
        items.extractItem(MODIFIER, 1, false);
        items.setStackInSlot(UPGRADE_OUT, result);
        setChanged();
    }

    public static int runeCost(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 5;
            case CHESTPLATE -> 8;
            case LEGGINGS -> 7;
            case BOOTS -> 4;
        };
    }

    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    items.getStackInSlot(i));
            items.setStackInSlot(i, ItemStack.EMPTY); // a screen still open on this block must not find them
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Tank", tank);
        tag.putInt("TankType", tankType);
        tag.putInt("Melt", meltProgress);
        tag.putInt("Craft", craftProgress);
        tag.putInt("Upgrade", upgradeProgress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag saved = tag.getCompound("Items").copy();
        saved.putInt("Size", SLOTS);
        items.deserializeNBT(saved);
        tank = tag.getInt("Tank");
        tankType = tag.getInt("TankType");
        meltProgress = tag.getInt("Melt");
        craftProgress = tag.getInt("Craft");
        upgradeProgress = tag.getInt("Upgrade");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.repalamod.grinder");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GrinderMenu(id, inventory, items, data, worldPosition);
    }
}
