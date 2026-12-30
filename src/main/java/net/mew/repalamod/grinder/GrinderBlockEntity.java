package net.mew.repalamod.grinder;

import net.mew.repalamod.modifier.Modifier;
import net.mew.repalamod.modifier.Modifiers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraftforge.registries.ForgeRegistries;

public class GrinderBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT = 0, PATTERN = 1, SOCKET = 2, OUTPUT = 3, TOOL = 4, MODIFIER = 5, UPGRADE_OUT = 6;
    public static final int SLOTS = 7;
    public static final int MAX = 100, MELT_TICKS = 16, CRAFT_TICKS = 140, ASSEMBLE_TICKS = 40, UPGRADE_TICKS = 60;
    private static final boolean REQUIRE_SOCKET = false;
    private static final ResourceLocation PALADIUM = new ResourceLocation("repalamod", "paladium_ingot");
    private static final ResourceLocation GREEN = new ResourceLocation("repalamod", "green_paladium_ingot");
    private static final ResourceLocation SOCKET_ITEM = new ResourceLocation("repalamod", "socket");

    private int tank, tankType, meltProgress, craftProgress, craftTotal = CRAFT_TICKS, upgradeProgress;
    private boolean formed, checked;

    public final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case INPUT -> {
                    int type = ingotType(stack);
                    yield type != 0 && (tankType == 0 || tankType == type);
                }
                case PATTERN -> GrinderRecipes.forPattern(stack) != null || GrinderRecipes.isHead(stack);
                case SOCKET -> isSocket(stack) || GrinderRecipes.isStick(stack);
                case TOOL -> Modifiers.isTool(stack);
                case MODIFIER -> Modifier.of(stack) != null;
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

    public static int ingotType(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (PALADIUM.equals(key)) return 1;
        if (GREEN.equals(key)) return 2;
        return 0;
    }

    public static boolean isSocket(ItemStack stack) {
        return SOCKET_ITEM.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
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
        int type = ingotType(items.getStackInSlot(INPUT));
        if (type == 0 || tank >= MAX || (tankType != 0 && tankType != type)) {
            meltProgress = 0;
            return;
        }
        if (++meltProgress < MELT_TICKS) return;
        meltProgress = 0;
        items.extractItem(INPUT, 1, false);
        tank++;
        tankType = type;
        setChanged();
    }

    private void craft() {
        ItemStack top = items.getStackInSlot(PATTERN);
        if (GrinderRecipes.isHead(top)) {
            assemble();
            return;
        }
        craftTotal = CRAFT_TICKS;
        GrinderRecipes.Recipe recipe = GrinderRecipes.forPattern(top);
        if (recipe == null || tankType == 0 || tank < recipe.cost()
                || (REQUIRE_SOCKET && !isSocket(items.getStackInSlot(SOCKET)))) {
            craftProgress = 0;
            return;
        }
        ItemStack result = GrinderRecipes.result(recipe, tankType == 2);
        ItemStack out = items.getStackInSlot(OUTPUT);
        boolean room = out.isEmpty()
                || (ItemStack.isSameItemSameTags(out, result) && out.getCount() < out.getMaxStackSize());
        if (result.isEmpty() || !room) {
            craftProgress = 0;
            return;
        }
        if (++craftProgress < CRAFT_TICKS) return;
        craftProgress = 0;
        tank -= recipe.cost();
        if (tank <= 0) {
            tank = 0;
            tankType = 0;
        }
        if (out.isEmpty()) {
            items.setStackInSlot(OUTPUT, result);
        } else {
            out.grow(1);
            items.setStackInSlot(OUTPUT, out);
        }
        setChanged();
    }

    private void assemble() {
        craftTotal = ASSEMBLE_TICKS;
        ItemStack result = GrinderRecipes.assemble(items.getStackInSlot(PATTERN), items.getStackInSlot(SOCKET));
        if (result.isEmpty() || !items.getStackInSlot(OUTPUT).isEmpty()) {
            craftProgress = 0;
            return;
        }
        if (++craftProgress < ASSEMBLE_TICKS) return;
        craftProgress = 0;
        items.extractItem(PATTERN, 1, false);
        items.extractItem(SOCKET, 1, false);
        items.setStackInSlot(OUTPUT, result);
        setChanged();
    }

    private void upgrade() {
        ItemStack tool = items.getStackInSlot(TOOL);
        Modifier modifier = Modifier.of(items.getStackInSlot(MODIFIER));
        if (tool.isEmpty() || modifier == null || !Modifiers.canAdd(tool, modifier)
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

    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    items.getStackInSlot(i));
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