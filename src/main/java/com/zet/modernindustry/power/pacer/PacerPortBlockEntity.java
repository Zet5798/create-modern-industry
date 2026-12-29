package com.zet.modernindustry.power.pacer;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Stable endpoints, including for Create pumps which cache a capability. All quantities for
 * formed chambers live in the controller. An unlinked {@code Drop Breech} keeps its own
 * magazine and drops live bombs destructively on a rising redstone edge.
 */
public class PacerPortBlockEntity extends SmartBlockEntity
        implements IFluidHandler, IItemHandler, IHaveGoggleInformation {
    private BlockPos owner;
    private long sealedCycle;
    private ItemStack localCharges = ItemStack.EMPTY;
    private boolean localFalling;
    private int localRemaining;
    private int localDuration;
    private int localDistance;
    private boolean localHigh;
    private BlockPos impactPos;
    private boolean lastSignal;
    private boolean sampleSignal = true;
    private float preview = -1;
    private int previewDistance;
    private boolean previewHigh;
    private Boolean previewClosed;

    public PacerPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    boolean canDisconnect() {
        if (localFalling) return false;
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
        boolean changed = !controller.equals(owner);
        owner = controller;
        if (changed) sealedCycle = 0;
        if (breech() && !localCharges.isEmpty() && level instanceof ServerLevel
                && level.isLoaded(controller)
                && level.getBlockEntity(controller) instanceof PacerConsoleBlockEntity c
                && c.owns(worldPosition)) {
            ItemStack remainder = c.insertCharge(localCharges, false);
            if (!ItemStack.matches(remainder, localCharges)) {
                localCharges = remainder;
                setChanged();
                changed = true;
            }
        }
        if (changed) notifyUpdate();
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
    // A cached handler can outlive the hatch. A linked controller across a chunk
    // boundary can also be temporarily unavailable. Neither case is standalone.
    private boolean magazineAvailable() {
        return !isRemoved() && breech() && level != null && (owner == null || level.isLoaded(owner));
    }

    @Override public int getSlotLimit(int slot) { return 16; }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot != 0 || !magazineAvailable()) return ItemStack.EMPTY;
        var c = controller();
        return c != null ? c.charges() : localCharges.copy();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && magazineAvailable() && stack.is(ModTags.PACER_CHARGES);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isItemValid(slot, stack)) return stack;
        var c = controller();
        if (c != null) return c.insertCharge(stack, simulate);
        if (!localCharges.isEmpty() && !ItemStack.isSameItemSameComponents(localCharges, stack)) return stack;
        int accepted = Math.min(stack.getCount(), Math.min(16, stack.getMaxStackSize()) - localCharges.getCount());
        if (accepted <= 0) return stack;
        if (!simulate) {
            localCharges = stack.copyWithCount(localCharges.getCount() + accepted);
            setChanged();
            notifyUpdate();
        }
        return stack.copyWithCount(stack.getCount() - accepted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != 0 || amount <= 0 || !magazineAvailable()) return ItemStack.EMPTY;
        var c = controller();
        if (c != null) return c.extractCharge(amount, simulate);
        if (localFalling || localCharges.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = localCharges.copyWithCount(Math.min(localCharges.getCount(), amount));
        if (!simulate) {
            localCharges.shrink(result.getCount());
            setChanged();
            notifyUpdate();
        }
        return result;
    }

    void triggerDrop(ServerLevel server, ItemStack oneCharge) {
        var console = controller();
        BlockPos impact = console != null && console.isFormed() ? console.sump()
                : PacerChamber.findImpact(server, worldPosition);
        impactPos = impact;
        localDistance = Math.max(1, worldPosition.getY() - impact.getY());
        localDuration = Math.max(10, 6 + localDistance);
        localRemaining = localDuration;
        localHigh = oneCharge.is(ModItems.HIGH_YIELD_FUSION_CAPSULE.get());
        localFalling = true;
        PacerChamber.clang(server, worldPosition);
        setChanged();
        notifyUpdate();
    }

    void dropLocalContents() {
        if (level != null && !level.isClientSide && breech() && !localCharges.isEmpty()) {
            Block.popResource(level, worldPosition, localCharges);
            localCharges = ItemStack.EMPTY;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || !breech()) return;
        if (!(level instanceof ServerLevel server)) {
            if (localFalling && localRemaining > 0) localRemaining--;
            return;
        }
        if (localFalling) {
            float progress = dropProgress(0);
            if (progress >= 0) {
                double y = worldPosition.getY() + 0.5 - progress * progress * localDistance;
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, y,
                        worldPosition.getZ() + 0.5, 2, 0.08, 0.15, 0.08, 0.03);
            }
            if (--localRemaining <= 0) {
                BlockPos target = impactPos != null ? impactPos : worldPosition.below();
                boolean high = localHigh;
                localFalling = false;
                localRemaining = localDuration = localDistance = 0;
                localHigh = false;
                impactPos = null;
                setChanged();
                notifyUpdate();
                PacerChamber.blast(server, worldPosition, target, high);
            } else {
                server.blockEntityChanged(worldPosition);
            }
            return;
        }
        if (!magazineAvailable()) {
            sampleSignal = true;
            return;
        }
        boolean powered = server.hasNeighborSignal(worldPosition);
        boolean edge = !sampleSignal && powered && !lastSignal;
        lastSignal = powered;
        sampleSignal = false;
        if (!edge) return;
        var c = controller();
        if (c != null) {
            if (c.manual() || !c.isFormed()) c.onBreechPulse(server);
            return;
        }
        if (!localCharges.isEmpty() && localCharges.is(ModTags.PACER_CHARGES)) {
            ItemStack one = localCharges.copyWithCount(1);
            localCharges.shrink(1);
            triggerDrop(server, one);
        }
    }

    public float shutter(float partialTick) {
        if (localFalling) return Math.clamp((1 - dropProgress(partialTick)) * 2.5f, 0, 1);
        var c = controller();
        return preview >= 0 ? 1 : c == null ? 0 : c.shutter(partialTick);
    }

    public float dropProgress(float partialTick) {
        if (localFalling && localDuration > 0)
            return Math.clamp(1f - (localRemaining - partialTick) / localDuration, 0, 1);
        var c = controller();
        return preview >= 0 ? preview : c == null ? -1 : c.dropProgress(partialTick);
    }

    public int dropDistance() {
        if (localFalling) return localDistance;
        var c = controller();
        return preview >= 0 ? previewDistance : c == null ? 0 : c.dropDistance();
    }

    public boolean highYield() {
        if (localFalling) return localHigh;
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
        if (breech()) {
            if (!magazineAvailable()) {
                tooltip.add(Component.translatable("modernindustry.pacer.unloaded"));
                return true;
            }
            tooltip.add(localCharges.isEmpty()
                    ? Component.translatable("modernindustry.pacer.breech.empty")
                    : Component.translatable("modernindustry.pacer.breech.standalone", localCharges.getCount()));
            return true;
        }
        tooltip.add(Component.translatable("modernindustry.pacer.unlinked"));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.write(tag, reg, clientPacket);
        if (owner != null) tag.putLong("Owner", owner.asLong());
        tag.putLong("Latch", sealedCycle);
        if (!localCharges.isEmpty()) tag.put("LocalCharges", localCharges.saveOptional(reg));
        if (localFalling) {
            tag.putBoolean("LocalFalling", true);
            tag.putInt("LocalRemaining", localRemaining);
            tag.putInt("LocalDuration", localDuration);
            tag.putInt("LocalDistance", localDistance);
            tag.putBoolean("LocalHigh", localHigh);
            if (impactPos != null && !clientPacket) tag.putLong("ImpactPos", impactPos.asLong());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean clientPacket) {
        super.read(tag, reg, clientPacket);
        owner = tag.contains("Owner") ? BlockPos.of(tag.getLong("Owner")) : null;
        sealedCycle = tag.getLong("Latch");
        localCharges = tag.contains("LocalCharges")
                ? ItemStack.parseOptional(reg, tag.getCompound("LocalCharges")) : ItemStack.EMPTY;
        localFalling = tag.getBoolean("LocalFalling");
        localRemaining = Math.clamp(tag.getInt("LocalRemaining"), 0, 200);
        localDuration = Math.clamp(tag.getInt("LocalDuration"), 0, 200);
        localDistance = Math.clamp(tag.getInt("LocalDistance"), 0, 144);
        localHigh = tag.getBoolean("LocalHigh");
        impactPos = tag.contains("ImpactPos") ? BlockPos.of(tag.getLong("ImpactPos")) : null;
        sampleSignal = true;
    }
}
