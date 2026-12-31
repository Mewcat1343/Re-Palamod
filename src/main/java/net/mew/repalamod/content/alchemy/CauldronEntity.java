package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.machine.TankBlockEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.capability.IFluidHandler;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The flowers in the core. Three bottles are filled from them, then they are used up. */
public class CauldronEntity extends BlockEntity {
    public static final int BOTTLES = 3, PER_BOTTLE = 250, PER_GLUEBALL = 500;
    private static final String FLOWERS = "Flowers", FILLED = "Filled";

    private final List<ItemStack> flowers = new ArrayList<>();
    private int filled;

    public CauldronEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.CAULDRON.get(), pos, state);
    }

    public List<ItemStack> flowers() {
        return List.copyOf(flowers);
    }

    /** Four casings around the core. */
    boolean formed() {
        return Direction.Plane.HORIZONTAL.stream().allMatch(side -> level.getBlockState(worldPosition.relative(side)).is(ModBlocks.CAULDRON_CASING.get()));
    }

    /** A flame, lava or magma under the core. */
    public boolean heated() {
        BlockState below = level.getBlockState(worldPosition.below());
        return below.getFluidState().is(FluidTags.LAVA) || below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.FIRE) || below.is(Blocks.SOUL_FIRE) || CampfireBlock.isLitCampfire(below);
    }

    /** The first tank standing on a casing with enough of a liquid the cauldron knows. */
    @Nullable
    TankBlockEntity tank() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(worldPosition.relative(side).above()) instanceof TankBlockEntity tank && tank.tank().getFluidAmount() >= PER_BOTTLE && Alchemy.Base.of(tank.tank().getFluid().getFluid()) != null) return tank;
        }
        return null;
    }

    /** A ball of glue from the saps of two tanks, or of one. Empty when they do not make any. */
    ItemStack mould() {
        List<TankBlockEntity> saps = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(worldPosition.relative(side).above()) instanceof TankBlockEntity tank && tank.tank().getFluidAmount() >= PER_GLUEBALL && sap(tank) != null
                    && saps.stream().noneMatch(other -> sap(other) == sap(tank))) saps.add(tank);
        }
        for (int count = Math.min(2, saps.size()); count > 0; count--) {
            Glueball ball = Glueball.of(sap(saps.get(0)), count == 2 ? sap(saps.get(1)) : null);
            if (ball == null) continue;
            for (TankBlockEntity tank : saps.subList(0, count)) tank.tank().drain(PER_GLUEBALL, IFluidHandler.FluidAction.EXECUTE);
            return new ItemStack(ball.item());
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    private static Sap sap(TankBlockEntity tank) {
        return Sap.of(tank.tank().getFluid().getFluid());
    }

    boolean add(ItemStack flower) {
        if (filled > 0 || flowers.size() >= Alchemy.FLOWERS || !Alchemy.essences().containsKey(flower.getItem())) return false;
        flowers.add(new ItemStack(flower.getItem()));
        changed();
        return true;
    }

    /** Empty once a bottle was filled: the flowers are boiled. */
    ItemStack takeBack() {
        if (filled > 0 || flowers.isEmpty()) return ItemStack.EMPTY;
        ItemStack last = flowers.remove(flowers.size() - 1);
        changed();
        return last;
    }

    /** What is missing before a bottle can be filled, null when nothing is. */
    @Nullable
    String missing() {
        if (!formed()) return "casing";
        if (tank() == null) return "tank";
        if (!heated()) return "heat";
        return flowers.isEmpty() ? "flowers" : null;
    }

    /** What the next bottle will hold. */
    ItemStack elixir() {
        TankBlockEntity tank = tank();
        return tank == null || missing() != null ? ItemStack.EMPTY : Alchemy.brew(flowers, Alchemy.Base.of(tank.tank().getFluid().getFluid()));
    }

    ItemStack fill() {
        TankBlockEntity tank = tank();
        ItemStack elixir = elixir();
        if (elixir.isEmpty()) return elixir;
        tank.tank().drain(PER_BOTTLE, IFluidHandler.FluidAction.EXECUTE);
        if (++filled >= BOTTLES) {
            filled = 0;
            flowers.clear();
        }
        changed();
        return elixir;
    }

    int left() {
        return flowers.isEmpty() ? 0 : BOTTLES - filled;
    }

    /** What falls out of a broken core. */
    List<ItemStack> spill() {
        return filled > 0 ? List.of() : flowers();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (ItemStack flower : flowers) list.add(flower.save(new CompoundTag()));
        tag.put(FLOWERS, list);
        tag.putInt(FILLED, filled);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        flowers.clear();
        for (Tag entry : tag.getList(FLOWERS, Tag.TAG_COMPOUND)) {
            ItemStack flower = ItemStack.of((CompoundTag) entry);
            if (!flower.isEmpty() && flowers.size() < Alchemy.FLOWERS) flowers.add(flower);
        }
        filled = Math.max(0, Math.min(BOTTLES - 1, tag.getInt(FILLED)));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
