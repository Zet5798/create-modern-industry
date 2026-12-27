package com.zet.modernindustry.power.pacer;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Stable endpoints, including for Create pumps which cache a capability. All quantities live
 * in the controller. Even a retained reference must check ownership, loading and the gate.
 */
public class PacerPortBlockEntity extends SmartBlockEntity
        implements IFluidHandler, IItemHandler, IHaveGoggleInformation {
    private BlockPos owner;
    private long sealedCycle;
    private float preview = -1;
    private int previewDistance;
    private boolean previewHigh;
    private Boolean previewClosed;

    public PacerPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    boolean canDisconnect() {
        if (owner == null) return true;
        if (level == null || !level.isLoaded(owner)) return false;
        var c = controller();
        return c == null || c.safeToEdit();
    }

    boolean availableTo(BlockPos controller) {
        if (owner == null || owner.equals(controller)) return true;
        return level.isLoaded(owner) && (!(level.getBlockEntity(owner) instanceof PacerConsoleBlockEntity c)
                || !c.owns(worldPosition));
    }

    void link(BlockPos controller) {
        if (controller.equals(owner)) return;
        owner = controller;
        sealedCycle = 0;
        notifyUpdate();
    }

    void latch(long cycle) {
        if (sealedCycle == cycle) return;
        sealedCycle = cycle;
        notifyUpdate();
    }

    boolean sealed(BlockPos controller, long cycle) {
        return controller.equals(owner) && cycle > 0 && sealedCycle == cycle;
    }

    private PacerConsoleBlockEntity controller() {
        if (isRemoved() || level == null || owner == null || !level.isLoaded(owner)) return null;
        return level.getBlockEntity(owner) instanceof PacerConsoleBlockEntity c && !c.isRemoved()
                && c.owns(worldPosition) ? c : null;
    }

    private boolean nozzle() { return getBlockState().is(PacerBlocks.SPRAY_NOZZLE.get()); }
    private boolean valve() { return getBlockState().is(PacerBlocks.BLAST_VALVE.get()); }
    boolean breech() { return getBlockState().is(PacerBlocks.DROP_BREECH.get()); }

    boolean fluidSide(Direction side) {
        return nozzle() && side == getBlockState().getValue(PacerNozzleBlock.FACING).getOpposite()
                || valve() && side == Direction.DOWN;
    }

    @Override public int getTanks() { return 1; }
    @Override public int getTankCapacity(int tank) { return PacerConsoleBlockEntity.SALT_CAPACITY; }

    @Override
    public FluidStack getFluidInTank(int tank) {
        var c = controller();
        if (tank != 0 || c == null || !c.operational()) return FluidStack.EMPTY;
        if (nozzle()) return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), c.coldSalt());
        if (valve() && sealedCycle == 0 && c.outletOpen())
            return new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), c.hotSalt());
        return FluidStack.EMPTY;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return tank == 0 && nozzle() && !fluid.isEmpty() && fluid.getFluid() == ModFluids.MOLTEN_SALT.getSource();
    }

    @Override
    public int fill(FluidStack fluid, FluidAction action) {
        if (!isFluidValid(0, fluid)) return 0;
        var c = controller();
        return c == null ? 0 : c.fillSalt(fluid.getAmount(), action.execute());
    }

    @Override
    public FluidStack drain(FluidStack fluid, FluidAction action) {
        return !fluid.isEmpty() && fluid.getFluid() == ModFluids.SUPERHEATED_MOLTEN_SALT.getSource()
                ? drain(fluid.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        if (!valve() || amount <= 0 || sealedCycle != 0) return FluidStack.EMPTY;
        var c = controller();
        if (c == null) return FluidStack.EMPTY;
        int drained = c.takeSalt(amount, action.execute());
        return drained == 0 ? FluidStack.EMPTY : new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), drained);
    }

    @Override public int getSlots() { return 1; }
    @Override public int getSlotLimit(int slot) { return 16; }

    @Override
    public ItemStack getStackInSlot(int slot) {
        var c = controller();
        return slot == 0 && breech() && c != null ? c.charges() : ItemStack.EMPTY;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && breech() && stack.is(ModTags.PACER_CHARGES);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        var c = controller();
        return c == null || !isItemValid(slot, stack) ? stack : c.insertCharge(stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        var c = controller();
        return c == null || !breech() || slot != 0 ? ItemStack.EMPTY : c.extractCharge(amount, simulate);
    }

    public float shutter(float partialTick) {
        var c = controller();
        return preview >= 0 ? 1 : c == null ? 0 : c.shutter(partialTick);
    }

    public float dropProgress(float partialTick) {
        var c = controller();
        return preview >= 0 ? preview : c == null ? -1 : c.dropProgress(partialTick);
    }

    public int dropDistance() {
        var c = controller();
        return preview >= 0 ? previewDistance : c == null ? 0 : c.dropDistance();
    }

    public boolean highYield() {
        var c = controller();
        return preview >= 0 ? previewHigh : c != null && c.highYield();
    }

    public float openProgress(float partialTick) {
        if (previewClosed != null) return previewClosed ? 0 : 1;
        var c = controller();
        return c == null ? 0 : c.valveProgress(partialTick);
    }

    public void previewDrop(float progress, int distance, boolean highYield) {
        if (level != null && level.isClientSide) {
            preview = progress;
            previewDistance = distance;
            previewHigh = highYield;
        }
    }

    public void previewValve(boolean closed) {
        if (level != null && level.isClientSide) previewClosed = closed;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        var c = controller();
        if (c != null) return c.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.translatable("modernindustry.pacer.unlinked"));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        if (owner != null) tag.putLong("Owner", owner.asLong());
        tag.putLong("Latch", sealedCycle);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        owner = tag.contains("Owner") ? BlockPos.of(tag.getLong("Owner")) : null;
        sealedCycle = tag.getLong("Latch");
    }
}
