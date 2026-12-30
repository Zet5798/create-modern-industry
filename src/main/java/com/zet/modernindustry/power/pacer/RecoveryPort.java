package com.zet.modernindustry.power.pacer;

import com.zet.modernindustry.registry.ModFluids;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Drain-only maintenance connection. A cached capability closes as soon as the plant re-forms. */
record RecoveryPort(PacerConsoleBlockEntity console) implements IFluidHandler {
    @Override public int getTanks() { return 3; }
    @Override public int getTankCapacity(int tank) {
        return switch (tank) {
            case 0, 1 -> PacerConsoleBlockEntity.SALT_CAPACITY;
            case 2 -> PacerConsoleBlockEntity.gasCapacity();
            default -> 0;
        };
    }

    @Override public FluidStack getFluidInTank(int tank) {
        if (!console.recovering()) return FluidStack.EMPTY;
        return switch (tank) {
            case 0 -> new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), console.coldSalt());
            case 1 -> new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), console.hotSalt());
            case 2 -> new FluidStack((Fluid) ModFluids.VENT_GAS.getSource(), console.gas());
            default -> FluidStack.EMPTY;
        };
    }

    @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
    @Override public int fill(FluidStack stack, FluidAction action) { return 0; }
    @Override public FluidStack drain(int amount, FluidAction action) {
        return drain(null, amount, action);
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        return drain(stack, stack.getAmount(), action);
    }

    private FluidStack drain(FluidStack requested, int amount, FluidAction action) {
        if (amount <= 0) return FluidStack.EMPTY;
        for (int i = 0; i < getTanks(); i++) {
            var stack = getFluidInTank(i);
            if (stack.isEmpty() || requested != null && !FluidStack.isSameFluidSameComponents(stack, requested)) continue;
            stack.setAmount(Math.min(stack.getAmount(), amount));
            if (action.execute()) console.recovered(i, stack.getAmount());
            return stack;
        }
        return FluidStack.EMPTY;
    }
}
