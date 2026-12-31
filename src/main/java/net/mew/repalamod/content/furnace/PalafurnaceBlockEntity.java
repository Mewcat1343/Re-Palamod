package net.mew.repalamod.content.furnace;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import org.jetbrains.annotations.Nullable;

public class PalafurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_UPGRADE = 3;

    private static final int[] SLOTS_UP = {SLOT_INPUT};
    private static final int[] SLOTS_DOWN = {SLOT_OUTPUT, SLOT_FUEL};
    private static final int[] SLOTS_SIDE = {SLOT_FUEL};

    private NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    private int litTime;
    private int litDuration;
    private int cookingProgress;
    private int cookingTotalTime;
    private double activeBoost = 1.0D;
    private double progressCarry;
    private float storedXp;

    private final RecipeManager.CachedCheck<Container, SmeltingRecipe> check = RecipeManager.createCheck(RecipeType.SMELTING);

    private final LazyOptional<? extends IItemHandler>[] handlers =
            SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> litTime;
                case 1 -> litDuration;
                case 2 -> cookingProgress;
                case 3 -> cookingTotalTime;
                case 4 -> (int) Math.round(speed() * 100.0D);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> litTime = value;
                case 1 -> litDuration = value;
                case 2 -> cookingProgress = value;
                case 3 -> cookingTotalTime = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public PalafurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(PalafurnaceRegistry.PALAFURNACE_BE.get(), pos, state);
    }

    private boolean isLit() {
        return litTime > 0;
    }

    private double speed() {
        double upgrade = items.get(SLOT_UPGRADE).is(ModItems.FURNACE_UPGRADE.get()) ? PalafurnaceBoosts.UPGRADE_SPEED : 1.0D;
        return (upgrade * activeBoost) * Math.max(0.1D, Profiles.server().get(Rate.FURNACE_SPEED));
    }

    protected int getBurnDuration(ItemStack fuel) {
        if (fuel.isEmpty()) {
            return 0;
        }
        return ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
    }

    private int totalCookTime(Level level) {
        return check.getRecipeFor(this, level).map(AbstractCookingRecipe::getCookingTime).orElse(200);
    }

    private boolean canBurn(RegistryAccess access, @Nullable SmeltingRecipe recipe) {
        if (items.get(SLOT_INPUT).isEmpty() || recipe == null) {
            return false;
        }
        ItemStack result = recipe.assemble(this, access);
        if (result.isEmpty()) {
            return false;
        }
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            return true;
        }
        if (!output.is(result.getItem())) {
            return false;
        }
        int total = output.getCount() + result.getCount();
        return total <= getMaxStackSize() && total <= output.getMaxStackSize();
    }

    private boolean burn(RegistryAccess access, @Nullable SmeltingRecipe recipe) {
        if (!canBurn(access, recipe)) {
            return false;
        }
        ItemStack input = items.get(SLOT_INPUT);
        ItemStack result = recipe.assemble(this, access);
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            items.set(SLOT_OUTPUT, result.copy());
        } else if (output.is(result.getItem())) {
            output.grow(result.getCount());
        }
        if (input.is(Items.WET_SPONGE) && !items.get(SLOT_FUEL).isEmpty() && items.get(SLOT_FUEL).is(Items.BUCKET)) {
            items.set(SLOT_FUEL, new ItemStack(Items.WATER_BUCKET));
        }
        input.shrink(1);
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PalafurnaceBlockEntity be) {
        boolean wasLit = be.isLit();
        boolean changed = false;

        if (be.isLit()) {
            be.litTime--;
            if (be.litTime <= 0) {
                be.activeBoost = 1.0D;
            }
        }

        ItemStack fuel = be.items.get(SLOT_FUEL);
        boolean hasInput = !be.items.get(SLOT_INPUT).isEmpty();
        boolean hasFuel = !fuel.isEmpty();

        if (be.isLit() || hasFuel && hasInput) {
            SmeltingRecipe recipe = hasInput ? be.check.getRecipeFor(be, level).orElse(null) : null;
            RegistryAccess access = level.registryAccess();

            if (!be.isLit() && be.canBurn(access, recipe)) {
                be.litTime = be.getBurnDuration(fuel);
                be.litDuration = be.litTime;
                if (be.isLit()) {
                    changed = true;
                    be.activeBoost = PalafurnaceBoosts.coalBoost(fuel);
                    if (fuel.hasCraftingRemainingItem()) {
                        be.items.set(SLOT_FUEL, fuel.getCraftingRemainingItem());
                    } else {
                        fuel.shrink(1);
                        if (fuel.isEmpty()) {
                            be.items.set(SLOT_FUEL, fuel.getCraftingRemainingItem());
                        }
                    }
                }
            }

            if (be.isLit() && be.canBurn(access, recipe)) {
                if (be.cookingTotalTime <= 0) {
                    be.cookingTotalTime = be.totalCookTime(level);
                }
                be.progressCarry += be.speed();
                int whole = (int) be.progressCarry;
                be.progressCarry -= whole;
                be.cookingProgress += whole;
                if (be.cookingProgress >= be.cookingTotalTime) {
                    be.cookingProgress = 0;
                    be.cookingTotalTime = be.totalCookTime(level);
                    if (be.burn(access, recipe)) {
                        be.storedXp += recipe.getExperience();
                    }
                    changed = true;
                }
            } else {
                be.cookingProgress = 0;
                be.progressCarry = 0.0D;
            }
        } else if (!be.isLit() && be.cookingProgress > 0) {
            be.cookingProgress = Mth.clamp(be.cookingProgress - 2, 0, be.cookingTotalTime);
        }

        if (wasLit != be.isLit()) {
            changed = true;
            state = state.setValue(PalafurnaceBlock.LIT, be.isLit());
            level.setBlock(pos, state, 3);
        }
        if (changed) {
            setChanged(level, pos, state);
        }
    }

    public void awardStoredExperience(Player player) {
        if (player.level() instanceof ServerLevel serverLevel) {
            awardStoredExperience(serverLevel, player.position());
        }
    }

    public void awardStoredExperience(ServerLevel serverLevel, Vec3 position) {
        if (storedXp <= 0.0F) {
            return;
        }
        int amount = Mth.floor(storedXp);
        float fraction = Mth.frac(storedXp);
        if (fraction != 0.0F && Math.random() < fraction) {
            amount++;
        }
        ExperienceOrb.award(serverLevel, position, amount);
        storedXp = 0.0F;
        setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.repalamod.palafurnace");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PalafurnaceMenu(id, inventory, this, dataAccess);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack previous = items.get(slot);
        boolean same = !stack.isEmpty() && ItemStack.isSameItemSameTags(previous, stack);
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        if (slot == SLOT_INPUT && !same && level != null) {
            cookingTotalTime = totalCookTime(level);
            cookingProgress = 0;
            progressCarry = 0.0D;
            setChanged();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_OUTPUT) {
            return false;
        }
        if (slot == SLOT_UPGRADE) {
            return stack.is(ModItems.FURNACE_UPGRADE.get());
        }
        if (slot == SLOT_FUEL) {
            return getBurnDuration(stack) > 0 || stack.is(Items.BUCKET) && !items.get(SLOT_FUEL).is(Items.BUCKET);
        }
        return true;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return SLOTS_DOWN;
        }
        return side == Direction.UP ? SLOTS_UP : SLOTS_SIDE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return direction != Direction.DOWN || slot != SLOT_FUEL || stack.is(Items.WATER_BUCKET) || stack.is(Items.BUCKET);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(4, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        litTime = tag.getInt("BurnTime");
        cookingProgress = tag.getInt("CookTime");
        cookingTotalTime = tag.getInt("CookTimeTotal");
        activeBoost = tag.contains("ActiveBoost") ? tag.getDouble("ActiveBoost") : 1.0D;
        storedXp = tag.getFloat("StoredXp");
        litDuration = getBurnDuration(items.get(SLOT_FUEL));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("BurnTime", litTime);
        tag.putInt("CookTime", cookingProgress);
        tag.putInt("CookTimeTotal", cookingTotalTime);
        tag.putDouble("ActiveBoost", activeBoost);
        tag.putFloat("StoredXp", storedXp);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!isRemoved() && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            if (side == Direction.UP) {
                return handlers[0].cast();
            }
            if (side == Direction.DOWN) {
                return handlers[1].cast();
            }
            return handlers[2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<? extends IItemHandler> handler : handlers) {
            handler.invalidate();
        }
    }
}
