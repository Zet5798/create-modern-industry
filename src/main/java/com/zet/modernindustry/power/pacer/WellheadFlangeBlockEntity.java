package com.zet.modernindustry.power.pacer;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.registry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Surface fluid manifold bridging the integrated {@link BoreholeCasingBlock} riser to a
 * linked {@link PacerConsoleBlockEntity}. Horizontal faces accept cooled Molten Salt, drain
 * Superheated Molten Salt, and expose Vent Gas to adjacent scrubbers/relief valves.
 */
public class WellheadFlangeBlockEntity extends SmartBlockEntity
        implements IFluidHandler, IHaveGoggleInformation {
    private BlockPos owner;

    public WellheadFlangeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    boolean availableTo(BlockPos pos) {
        return owner == null || owner.equals(pos) || level.isLoaded(owner) && controller() == null;
    }

    void link(BlockPos controller) {
        if (controller.equals(owner)) return;
        owner = controller;
        notifyUpdate();
    }

    @Nullable
    PacerConsoleBlockEntity controller() {
        var c = displayConsole();
        return c != null && c.ownsWellhead(worldPosition) ? c : null;
    }

    /** Keep a linked console's diagnostics readable when a leak disables the fluid ports. */
    @Nullable
    public PacerConsoleBlockEntity displayConsole() {
        if (isRemoved() || level == null || owner == null || !level.isLoaded(owner)) return null;
        return level.getBlockEntity(owner) instanceof PacerConsoleBlockEntity c && !c.isRemoved()
                && c.wellhead().equals(worldPosition) ? c : null;
    }

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? this : null;
    }

    @Override public int getTanks() { return 4; }
    @Override public int getTankCapacity(int tank) {
        return switch (tank) {
            case 0, 1, 3 -> PacerConsoleBlockEntity.SALT_CAPACITY;
            case 2 -> GasScrubberBlockEntity.CAPACITY;
            default -> 0;
        };
    }

    // Only filtered gas requests may draw the scrubber's finished product. An
    // unfiltered salt pump must never switch to gas when the hot tank empties.
    private IFluidHandler recoveredGas(PacerConsoleBlockEntity c) {
        var scrubber = c == null ? null : c.scrubber();
        return scrubber == null ? null : scrubber.getFluidHandler(Direction.UP);
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        var c = controller();
        if (c == null || !c.operational()) return FluidStack.EMPTY;
        if (tank == 2) {
            var gas = recoveredGas(c);
            return gas == null ? FluidStack.EMPTY : gas.getFluidInTank(0).copy();
        }
        if (tank == 0) return new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), c.coldSalt());
        if (tank == 3)
            // Filtered view of the same hotSalt pool at heatTier == 4 so Create Smart Fluid Pipes can
            // extract critical_molten_salt without switching unfiltered drain(int) lines mid-run.
            return c.outletOpen() && c.heatTier() >= 4
                    ? new FluidStack((Fluid) ModFluids.CRITICAL_MOLTEN_SALT.getSource(), c.hotSalt())
                    : FluidStack.EMPTY;
        return tank == 1 && c.outletOpen() ? new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), c.hotSalt())
                : FluidStack.EMPTY;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return tank == 0 && !stack.isEmpty() && stack.getFluid() == ModFluids.MOLTEN_SALT.getSource();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || resource.getFluid() != ModFluids.MOLTEN_SALT.getSource()) return 0;
        var c = controller();
        return c == null ? 0 : c.fillSalt(resource.getAmount(), action.execute());
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (!resource.isEmpty() && resource.getFluid() == ModFluids.VENT_GAS.getSource()) {
            var gas = recoveredGas(controller());
            return gas == null ? FluidStack.EMPTY : gas.drain(resource, action);
        }
        if (!resource.isEmpty() && resource.getFluid() == ModFluids.CRITICAL_MOLTEN_SALT.getSource()) {
            var c = controller();
            if (c == null || !c.outletOpen() || c.heatTier() < 4) return FluidStack.EMPTY;
            int drained = c.takeSalt(resource.getAmount(), action.execute());
            return drained == 0 ? FluidStack.EMPTY
                    : new FluidStack((Fluid) ModFluids.CRITICAL_MOLTEN_SALT.getSource(), drained);
        }
        if (resource.isEmpty() || resource.getFluid() != ModFluids.SUPERHEATED_MOLTEN_SALT.getSource())
            return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) return FluidStack.EMPTY;
        var c = controller();
        if (c == null || !c.outletOpen()) return FluidStack.EMPTY;
        int drained = c.takeSalt(maxDrain, action.execute());
        return drained == 0 ? FluidStack.EMPTY
                : new FluidStack((Fluid) ModFluids.SUPERHEATED_MOLTEN_SALT.getSource(), drained);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        var c = displayConsole();
        if (c != null) return c.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.translatable("modernindustry.pacer.wellhead.unlinked"));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        if (owner != null) tag.putLong("Owner", owner.asLong());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        owner = tag.contains("Owner") ? BlockPos.of(tag.getLong("Owner")) : null;
    }
}
