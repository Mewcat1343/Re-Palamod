package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.machine.MachineRegistry;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The cracker of geodes: one at a time, opened by tightening its vise, without fuel. Its two seconds are those of Paladium. */
public class GeodeCrackerEntity extends GeodeMachineEntity {
    public static final int TIME = 40;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return working ? progress : -1;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 1;
        }
    };

    public GeodeCrackerEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.GEODE_CRACKER.get(), pos, state, 1);
    }

    @Override
    public ContainerData data() {
        return data;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return !working && raw(stack);
    }

    @Override
    protected boolean isOutput(int slot) {
        return !items.getStackInSlot(slot).isEmpty() && !raw(items.getStackInSlot(slot));
    }

    @Override
    protected int slotLimit(int slot) {
        return 1;
    }

    /** Tightens the vise on the geode. */
    public boolean press() {
        if (working || !raw(items.getStackInSlot(0))) return false;
        progress = 0;
        working(true);
        level.playSound(null, worldPosition, ModSounds.GEODE_CRACKER.get(), SoundSource.BLOCKS, 0.8F, 1);
        return true;
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (!working) return;
        if (raw(items.getStackInSlot(0)) && ++progress < TIME) return;
        if (items.getStackInSlot(0).getItem() instanceof GeodeItem geode && !geode.opened) {
            items.setStackInSlot(0, new ItemStack(geode.rarity.opened()));
            level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.35F, 1.4F);
        }
        progress = 0;
        working(false);
    }

    /** At rest it shows no geode. */
    @Override
    public String model() {
        return working ? "cave/geode_cracker_on" : "cave/geode_cracker";
    }

    @Override
    public String texture() {
        return "cave/geode_cracker";
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        super.loadMachine(tag);
        // the cracker of the earlier versions kept its geode alone
        if (tag.contains("Geode")) items.setStackInSlot(0, ItemStack.of(tag.getCompound("Geode")));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GeodeCrackerMenu(id, inventory, this);
    }
}
