package com.zet.modernindustry.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Server-side input accounting shared by Basin and Belt/Depot processing. */
public final class MachineFluidInputs {
    private record Drain(IFluidHandler source, FluidStack view, FluidStack stack) {}

    private final Runnable markChanged;
    private final List<FluidTank> refunds = new ArrayList<>();

    public MachineFluidInputs(Runnable markChanged) {
        this.markChanged = markChanged;
    }

    public boolean canSupply(List<IFluidHandler> sources, List<SizedFluidIngredient> ingredients) {
        return ingredients.isEmpty() || reserve(sources, ingredients, null);
    }

    /**
     * A handler may expose the same fluid in multiple tanks or on multiple faces.
     * Reserve by handler and exact fluid, asking SIMULATE for the cumulative amount
     * because drain(stack) addresses the handler, not an individual tank.
     */
    private boolean reserve(List<IFluidHandler> sources, List<SizedFluidIngredient> ingredients, List<Drain> plan) {
        for (int i = 0; i < ingredients.size(); i++) {
            SizedFluidIngredient ingredient = ingredients.get(i);
            int needed = ingredient.amount();
            for (int s = 0; s < refunds.size() + sources.size() && needed > 0; s++) {
                IFluidHandler source = s < refunds.size() ? refunds.get(s) : sources.get(s - refunds.size());
                for (int t = 0; t < source.getTanks() && needed > 0; t++) {
                    FluidStack visible = source.getFluidInTank(t);
                    if (visible.isEmpty() || !ingredient.ingredient().test(visible))
                        continue;
                    FluidStack reserved = findReservation(plan, source, visible);
                    int previous = reserved.getAmount();
                    int requested = previous + Math.min(needed, Integer.MAX_VALUE - previous);
                    FluidStack available = source.drain(visible.copyWithAmount(requested), FluidAction.SIMULATE);
                    if (!FluidStack.isSameFluidSameComponents(available, visible) || available.getAmount() <= previous)
                        continue;
                    int total = Math.min(requested, available.getAmount());
                    needed -= total - previous;
                    // Typical per-tick lookup needs just one successful simulation.
                    if (plan == null && needed == 0 && i == ingredients.size() - 1)
                        return true;
                    if (plan == null)
                        plan = new ArrayList<>();
                    if (reserved.isEmpty())
                        plan.add(new Drain(source, visible, visible.copyWithAmount(total)));
                    else
                        reserved.setAmount(total);
                }
            }
            if (needed > 0)
                return false;
        }
        return true;
    }

    private static FluidStack findReservation(List<Drain> plan, IFluidHandler source, FluidStack visible) {
        if (plan != null) {
            for (Drain drain : plan) {
                // Distinct ports on a shared tank can expose the same live stack.
                if (drain.view == visible || (drain.source == source
                        && FluidStack.isSameFluidSameComponents(drain.stack, visible)))
                    return drain.stack;
            }
        }
        return FluidStack.EMPTY;
    }

    /** The caller consumes items only after all of the planned fluid has arrived. */
    public boolean consume(List<IFluidHandler> sources, List<SizedFluidIngredient> ingredients, BooleanSupplier commit) {
        if (ingredients.isEmpty())
            return commit.getAsBoolean();
        List<Drain> plan = new ArrayList<>();
        if (!reserve(sources, ingredients, plan))
            return false;
        int taken = 0;
        for (Drain drain : plan) {
            FluidStack actual = drain.source.drain(drain.stack.copy(), FluidAction.EXECUTE);
            if (!FluidStack.matches(actual, drain.stack)) {
                refund(drain.source, actual);
                break;
            }
            taken++;
        }
        boolean success = taken == plan.size() && commit.getAsBoolean();
        if (!success) {
            while (taken > 0) {
                Drain drain = plan.get(--taken);
                refund(drain.source, drain.stack);
            }
        } else if (!refunds.isEmpty()) {
            refunds.removeIf(FluidTank::isEmpty);
            markChanged.run();
        }
        return success;
    }

    private void refund(IFluidHandler source, FluidStack stack) {
        if (stack.isEmpty())
            return;
        int remainder = stack.getAmount() - source.fill(stack, FluidAction.EXECUTE);
        if (remainder > 0) {
            // Output-only neighbours can refuse a return. Spend these inputs first
            // on the next compatible job, even if the chunk unloads in between.
            retain(stack.copyWithAmount(remainder));
            markChanged.run();
        }
    }

    private void retain(FluidStack stack) {
        FluidTank tank = new FluidTank(stack.getAmount());
        tank.setFluid(stack);
        refunds.add(tank);
    }

    public void write(CompoundTag tag, HolderLookup.Provider registries) {
        if (!refunds.isEmpty()) {
            ListTag list = new ListTag();
            for (FluidTank tank : refunds)
                list.add(tank.getFluid().save(registries));
            tag.put("PendingFluidInputs", list);
        }
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        refunds.clear();
        ListTag list = tag.getList("PendingFluidInputs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            FluidStack stack = FluidStack.parseOptional(registries, list.getCompound(i));
            if (!stack.isEmpty())
                retain(stack);
        }
    }
}
