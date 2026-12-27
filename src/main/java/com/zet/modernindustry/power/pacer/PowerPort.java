package com.zet.modernindustry.power.pacer;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A single unidirectional tank. Only the owning machine may consume inputs or
 * credit products, so a pair of local tanks can be committed without re-entry.
 */
final class PowerPort implements IFluidHandler {
    private final FluidTank tank;
    private final boolean inlet;
    private final BooleanSupplier connected;
    private final Runnable changed;

    PowerPort(int capacity, boolean inlet, Predicate<FluidStack> accepts, BooleanSupplier connected, Runnable changed) {
        this.tank = new FluidTank(capacity, accepts);
        this.inlet = inlet;
        this.connected = connected;
        this.changed = changed;
    }

    int amount() { return tank.getFluidAmount(); }
    int space() { return tank.getSpace(); }
    int comparator() { return (15 * amount() + tank.getCapacity() - 1) / tank.getCapacity(); }

    // Internal methods never notify neighbours while another tank is mid-commit.
    void consume(int amount) {
        if (!inlet || amount <= 0 || amount > amount())
            throw new IllegalStateException("Invalid input reservation");
        if (amount == amount())
            tank.setFluid(FluidStack.EMPTY);
        else
            tank.getFluid().shrink(amount);
    }

    void credit(Fluid fluid, int amount) {
        if (inlet || amount <= 0 || amount > space())
            throw new IllegalStateException("Invalid output reservation");
        if (tank.isEmpty())
            tank.setFluid(new FluidStack(fluid, amount));
        else
            tank.getFluid().grow(amount);
    }

    void write(CompoundTag tag, String key, HolderLookup.Provider registry) {
        tag.put(key, tank.writeToNBT(registry, new CompoundTag()));
    }

    void read(CompoundTag tag, String key, HolderLookup.Provider registry) {
        tank.readFromNBT(registry, tag.getCompound(key));
        if (!tank.isEmpty() && !tank.isFluidValid(tank.getFluid()))
            tank.setFluid(FluidStack.EMPTY);
        if (amount() > tank.getCapacity())
            tank.setFluid(tank.getFluid().copyWithAmount(tank.getCapacity()));
    }

    @Override public int getTanks() { return 1; }
    @Override public int getTankCapacity(int index) { return index == 0 ? tank.getCapacity() : 0; }
    @Override public FluidStack getFluidInTank(int index) {
        return index == 0 && connected.getAsBoolean() ? tank.getFluid() : FluidStack.EMPTY;
    }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        return index == 0 && inlet && !stack.isEmpty() && tank.isFluidValid(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (!inlet || !connected.getAsBoolean())
            return 0;
        int filled = tank.fill(resource, action);
        if (action.execute() && filled > 0)
            changed.run();
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (!FluidStack.isSameFluidSameComponents(resource, tank.getFluid()))
            return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        if (inlet || amount <= 0 || !connected.getAsBoolean())
            return FluidStack.EMPTY;
        FluidStack result = tank.drain(amount, action);
        if (action.execute() && !result.isEmpty())
            changed.run();
        return result;
    }
}
